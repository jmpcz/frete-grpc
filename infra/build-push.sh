#!/usr/bin/env bash
# Build e publicacao das imagens no Google Artifact Registry.
# Uso:  PROJETO=sd-2026-jm REGIAO=us-central1 GATEWAY_URL=https://api-gateway-xxxx.run.app ./infra/build-push.sh
set -euo pipefail

PROJETO="${PROJETO:-sd-2026-jm}"
REGIAO="${REGIAO:-us-central1}"
REPO="${REPO:-frete-grpc}"
TAG="${TAG:-v1}"
# URL HTTPS do gateway, assada no frontend em tempo de build.
# Deixe vazio na primeira rodada; apos o deploy do gateway (Parte 2), rode de novo com GATEWAY_URL setado.
GATEWAY_URL="${GATEWAY_URL:-}"

BASE="${REGIAO}-docker.pkg.dev/${PROJETO}/${REPO}"

echo ">> Criando repositorio no Artifact Registry (ignora se ja existir)"
gcloud artifacts repositories create "$REPO" \
  --repository-format=docker --location="$REGIAO" \
  --description="Imagens do frete-grpc" 2>/dev/null || true

echo ">> Autenticando o Docker no Artifact Registry"
gcloud auth configure-docker "${REGIAO}-docker.pkg.dev" --quiet

echo ">> Build das imagens (contexto = raiz do repositorio)"
docker build -f Dockerfile.servidor -t "$BASE/frete-service:$TAG"    .
docker build -f Dockerfile.pedidos  -t "$BASE/pedidos-service:$TAG"  .
docker build -f Dockerfile.usuarios -t "$BASE/usuarios-service:$TAG" .
docker build -f Dockerfile.gateway  -t "$BASE/api-gateway:$TAG"      .
docker build -f Dockerfile.frontend --build-arg VITE_GATEWAY_URL="$GATEWAY_URL" -t "$BASE/frontend:$TAG" .

echo ">> Push das imagens"
for IMG in frete-service pedidos-service usuarios-service api-gateway frontend; do
  docker push "$BASE/$IMG:$TAG"
done

echo ">> Pronto. Imagens em $BASE (tag $TAG):"
echo "   $BASE/frete-service:$TAG"
echo "   $BASE/pedidos-service:$TAG"
echo "   $BASE/usuarios-service:$TAG"
echo "   $BASE/api-gateway:$TAG"
echo "   $BASE/frontend:$TAG"
