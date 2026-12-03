#!/usr/bin/env bash
# Prova de aceite da Parte 2: fluxo ponta a ponta no backend gerenciado.
# Uso: GW=https://api-gateway-xxxx.run.app ./infra/smoke-cloud.sh
set -euo pipefail
GW="${GW:-https://<URL_PUBLICA_DO_GATEWAY>}"   # sem barra no final
GW="${GW%/}"

echo "1) health"; curl -fsS "$GW/health" | grep -q '"status":"UP"' && echo "  OK"

echo "2) login (admin seed)"
TOKEN=$(curl -fsS -X POST "$GW/api/v1/auth/login" -H 'Content-Type: application/json' \
  -d '{"email":"admin@frete.local","senha":"admin123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')
[ -n "$TOKEN" ] && echo "  OK (token recebido)"

echo "3) criar pedido -> 201 + codigo de rastreio (prova que gateway->pedidos->frete e o banco funcionam)"
RESP=$(curl -fsS -X POST "$GW/api/v1/pedidos" -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"item":"notebook","quantidade":2,"destinatario":"Maria","cepOrigem":"74000000","cepDestino":"01000000","modalidade":"EXPRESSO","pesoGramas":2200,"comprimentoCm":40,"larguraCm":30,"alturaCm":8,"valorDeclaradoCentavos":750000}')
echo "$RESP" | grep -q '"status":"CRIADO"' && echo "  OK -> $RESP"

echo "4) listar -> pedido veio do Cloud SQL"
curl -fsS "$GW/api/v1/pedidos?page=0&size=5" -H "Authorization: Bearer $TOKEN" | grep -q '"codigoRastreio":"FJ' && echo "  OK"

echo "5) seguranca: sem token -> 401"
CODE=$(curl -s -o /dev/null -w '%{http_code}' "$GW/api/v1/pedidos")
[ "$CODE" = "401" ] && echo "  OK (401)"

echo "TUDO OK — backend gerenciado funcionando ponta a ponta."
