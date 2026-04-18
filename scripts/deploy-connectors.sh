#!/usr/bin/env bash
# =============================================================================
# DataSync — Connector Deploy Script
# Kafka Connect REST API'sine Debezium ve Elasticsearch sink connector'larını
# kaydeder. Kafka Connect hazır olana kadar bekler.
# =============================================================================
set -euo pipefail

CONNECT_URL="${KAFKA_CONNECT_URL:-http://localhost:8083}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CONNECTOR_DIR="$(cd "$SCRIPT_DIR/../connectors" && pwd)"

wait_for_connect() {
    echo "Kafka Connect bekleniyor: $CONNECT_URL ..."
    for i in $(seq 1 30); do
        if curl -sf "$CONNECT_URL/connectors" > /dev/null 2>&1; then
            echo "Kafka Connect hazır."
            return 0
        fi
        echo "  Deneme $i/30 — 5 saniye bekleniyor..."
        sleep 5
    done
    echo "HATA: Kafka Connect 150 saniye içinde ayağa kalkmadı." >&2
    exit 1
}

deploy_connector() {
    local file="$1"
    local name
    name=$(python3 -c "import json,sys; d=json.load(open('$file')); print(d['name'])" 2>/dev/null \
           || node -e "console.log(JSON.parse(require('fs').readFileSync('$file')).name)" 2>/dev/null \
           || grep -o '"name": *"[^"]*"' "$file" | head -1 | sed 's/.*: *"//' | tr -d '"')

    echo "──────────────────────────────────────────"
    echo "Connector: $name"

    # Mevcut connector varsa sil (temiz deploy)
    if curl -sf "$CONNECT_URL/connectors/$name" > /dev/null 2>&1; then
        echo "  Mevcut connector siliniyor..."
        curl -sf -X DELETE "$CONNECT_URL/connectors/$name"
        sleep 2
    fi

    echo "  Kaydediliyor..."
    response=$(curl -sf -X POST "$CONNECT_URL/connectors" \
        -H "Content-Type: application/json" \
        -d @"$file")

    echo "  Yanıt: $response"
    echo "  Durum kontrol ediliyor..."
    sleep 3
    curl -sf "$CONNECT_URL/connectors/$name/status" | \
        python3 -c "import json,sys; d=json.load(sys.stdin); print('  Durum:', d['connector']['state'])" 2>/dev/null || true
    echo ""
}

wait_for_connect

echo "=========================================="
echo "DataSync Connector Deployment"
echo "=========================================="

deploy_connector "$CONNECTOR_DIR/debezium-postgres-connector.json"
# ES Sink Connector kaldırıldı: transformation-service ES'e doğrudan yazar.

echo "=========================================="
echo "Tüm connector'lar deploy edildi."
echo "Kafka Connect UI: http://localhost:8090"
echo "=========================================="
