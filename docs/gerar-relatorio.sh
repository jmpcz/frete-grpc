#!/usr/bin/env bash
# Preenche a tabela de URLs do relatorio com as do Cloud Run e gera o PDF (Chrome headless).
# Uso: ./docs/gerar-relatorio.sh            (busca as URLs com gcloud)
#      PULAR_URLS=1 ./docs/gerar-relatorio.sh (so gera o PDF)
set -euo pipefail

REGIAO="${REGIAO:-us-central1}"
DIR="$(cd "$(dirname "$0")" && pwd)"
HTML="$DIR/relatorio-tecnico.html"
PDF="$DIR/relatorio-tecnico.pdf"

if [ "${PULAR_URLS:-0}" != "1" ]; then
  echo ">> Buscando URLs do Cloud Run"
  url() { gcloud run services describe "$1" --region="$REGIAO" --format='value(status.url)'; }
  for par in URL_FRONTEND:frontend URL_GATEWAY:api-gateway URL_FRETE:frete-service \
             URL_PEDIDOS:pedidos-service URL_USUARIOS:usuarios-service; do
    MARCA="${par%%:*}"; SERVICO="${par#*:}"
    VALOR=$(url "$SERVICO")
    [ -n "$VALOR" ] || { echo "!! servico $SERVICO sem URL"; exit 1; }
    sed -i.bak "s#<code>$MARCA</code>#<code>$VALOR</code>#" "$HTML" && rm -f "$HTML.bak"
    echo "   $SERVICO -> $VALOR"
  done
fi

CHROME="${CHROME:-}"
for c in google-chrome chromium chromium-browser "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"; do
  [ -z "$CHROME" ] && command -v "$c" >/dev/null 2>&1 && CHROME="$c"
done
[ -n "$CHROME" ] || { echo "!! Chrome nao encontrado (defina CHROME=...)"; exit 1; }

echo ">> Gerando $PDF"
"$CHROME" --headless=new --disable-gpu --no-pdf-header-footer \
  --print-to-pdf="$PDF" "file://$HTML" 2>/dev/null
echo ">> Pronto. Confira no leitor de PDF: devem ser 5 paginas."
