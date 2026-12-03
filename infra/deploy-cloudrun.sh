#!/usr/bin/env bash
# Deploy do backend em servicos gerenciados: Cloud Run (4 servicos) + Cloud SQL + Secret Manager.
# Uso:
#   DB_SENHA='<senha_forte>' JWT='<segredo_48+bytes>' ./infra/deploy-cloudrun.sh
# Cada passo e idempotente (ignora recursos ja existentes), entao pode ser rodado de novo
# no redeploy apos a Parte 3. Para pular passos: PULAR_BUILD=1, PULAR_VM=1.
set -euo pipefail

PROJETO="${PROJETO:-sd-2026-jm}"
REGIAO="${REGIAO:-us-central1}"
ZONA="${ZONA:-us-central1-a}"
REPO="${REPO:-frete-grpc}"
TAG="${TAG:-v1}"
INSTANCIA_SQL="${INSTANCIA_SQL:-sd-postgres-jm}"
VM="${VM:-instance-sd-server-jm}"
CORS_ORIGINS="${CORS_ORIGINS:-*}"
DB_SENHA="${DB_SENHA:-}"
JWT="${JWT:-}"

BASE="${REGIAO}-docker.pkg.dev/${PROJETO}/${REPO}"

# Extrai so o host de uma URL do Cloud Run: o gRPC sobre TLS espera host:443, sem esquema.
host_de() { gcloud run services describe "$1" --region="$REGIAO" --format='value(status.url)' | sed -E 's#^https://##; s#/$##'; }

# ---------------------------------------------------------------- Passo 0
echo ">> Passo 0: projeto e APIs"
gcloud config set project "$PROJETO"
gcloud services enable run.googleapis.com sqladmin.googleapis.com \
  artifactregistry.googleapis.com secretmanager.googleapis.com

# ---------------------------------------------------------------- Passo 1
if [ "${PULAR_BUILD:-0}" != "1" ]; then
  echo ">> Passo 1: build e push das imagens"
  PROJETO="$PROJETO" REGIAO="$REGIAO" REPO="$REPO" TAG="$TAG" ./infra/build-push.sh
fi

# ---------------------------------------------------------------- Passo 2
echo ">> Passo 2: Cloud SQL"
if ! gcloud sql instances describe "$INSTANCIA_SQL" >/dev/null 2>&1; then
  [ -n "$DB_SENHA" ] || { echo "!! defina DB_SENHA para criar a instancia"; exit 1; }
  gcloud sql instances create "$INSTANCIA_SQL" --database-version=POSTGRES_16 \
    --tier=db-f1-micro --region="$REGIAO" --root-password="$DB_SENHA"
else
  echo "   instancia $INSTANCIA_SQL ja existe, reutilizando"
fi
for BANCO in db_pedidos db_usuarios; do
  gcloud sql databases create "$BANCO" --instance="$INSTANCIA_SQL" 2>/dev/null \
    || echo "   banco $BANCO ja existe"
done
CONN=$(gcloud sql instances describe "$INSTANCIA_SQL" --format='value(connectionName)')
echo "   CONN=$CONN"

# ---------------------------------------------------------------- Passo 3
echo ">> Passo 3: Secret Manager"
cria_segredo() {
  if gcloud secrets describe "$1" >/dev/null 2>&1; then
    echo "   segredo $1 ja existe"
  else
    [ -n "$2" ] || { echo "!! valor vazio para o segredo $1"; exit 1; }
    printf '%s' "$2" | gcloud secrets create "$1" --data-file=-
  fi
}
cria_segredo JWT_SEGREDO "$JWT"
cria_segredo DB_PASSWORD "$DB_SENHA"

NUM_PROJETO=$(gcloud projects describe "$PROJETO" --format='value(projectNumber)')
SA="${NUM_PROJETO}-compute@developer.gserviceaccount.com"
for S in JWT_SEGREDO DB_PASSWORD; do
  gcloud secrets add-iam-policy-binding "$S" --member="serviceAccount:$SA" \
    --role=roles/secretmanager.secretAccessor >/dev/null
done
# A SA padrao tambem precisa falar com o Cloud SQL pelo Socket Factory.
gcloud projects add-iam-policy-binding "$PROJETO" --member="serviceAccount:$SA" \
  --role=roles/cloudsql.client >/dev/null

# ---------------------------------------------------------------- Passo 4
echo ">> Passo 4.1: frete-service"
gcloud run deploy frete-service --image "$BASE/frete-service:$TAG" --region="$REGIAO" \
  --use-http2 --allow-unauthenticated --port=8080
HOST_FRETE=$(host_de frete-service)

echo ">> Passo 4.2: usuarios-service"
gcloud run deploy usuarios-service --image "$BASE/usuarios-service:$TAG" --region="$REGIAO" \
  --use-http2 --allow-unauthenticated --port=8080 --add-cloudsql-instances="$CONN" \
  --set-env-vars="^@^DB_URL=jdbc:postgresql:///db_usuarios?cloudSqlInstance=$CONN&socketFactory=com.google.cloud.sql.postgres.SocketFactory@DB_USER=postgres" \
  --set-secrets=DB_PASSWORD=DB_PASSWORD:latest
HOST_USUARIOS=$(host_de usuarios-service)

echo ">> Passo 4.3: pedidos-service"
gcloud run deploy pedidos-service --image "$BASE/pedidos-service:$TAG" --region="$REGIAO" \
  --use-http2 --allow-unauthenticated --port=8080 --add-cloudsql-instances="$CONN" \
  --set-env-vars="^@^DB_URL=jdbc:postgresql:///db_pedidos?cloudSqlInstance=$CONN&socketFactory=com.google.cloud.sql.postgres.SocketFactory@DB_USER=postgres@FRETE_ALVO=$HOST_FRETE:443@GRPC_TLS=true" \
  --set-secrets=DB_PASSWORD=DB_PASSWORD:latest
HOST_PEDIDOS=$(host_de pedidos-service)

echo ">> Passo 4.4: api-gateway (HTTP/1, porta de entrada publica)"
gcloud run deploy api-gateway --image "$BASE/api-gateway:$TAG" --region="$REGIAO" \
  --allow-unauthenticated --port=8080 \
  --set-env-vars="^@^FRETE_ALVO=$HOST_FRETE:443@PEDIDOS_ALVO=$HOST_PEDIDOS:443@USUARIOS_ALVO=$HOST_USUARIOS:443@GRPC_TLS=true@CORS_ORIGINS=$CORS_ORIGINS" \
  --set-secrets=JWT_SEGREDO=JWT_SEGREDO:latest
URL_GATEWAY=$(gcloud run services describe api-gateway --region="$REGIAO" --format='value(status.url)')

# ---------------------------------------------------------------- Passo 5
if [ "${PULAR_VM:-0}" != "1" ]; then
  echo ">> Passo 5: desligando a VM classica $VM"
  gcloud compute instances stop "$VM" --zone="$ZONA" 2>/dev/null || echo "   VM $VM nao encontrada (ja excluida?)"
  gcloud compute instances describe "$VM" --zone="$ZONA" --format='value(status)' 2>/dev/null || true
fi

# ---------------------------------------------------------------- Resumo
echo ">> URLs HTTPS:"
gcloud run services list --region="$REGIAO" --format='table(metadata.name,status.url)'
echo
echo ">> Gateway: $URL_GATEWAY"
echo "   Passo 6: GW=$URL_GATEWAY ./infra/smoke-cloud.sh"
echo "   Frontend: GATEWAY_URL=$URL_GATEWAY ./infra/build-push.sh"
