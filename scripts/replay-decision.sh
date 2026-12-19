#!/bin/sh
# Rejoue la dernière décision publiée pour la référence donnée sur le Kafka local.
set -eu
cd "$(dirname "$0")/.."
reference=${1:?Fournir la référence de la demande traitée}
docker compose exec -T kafka bash -s -- "$reference" <<'KAFKA'
set -eu
cd /opt/kafka/bin
topic=ebank.credit.v1
record=$(./kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic "$topic" \
    --partition 0 --offset earliest --timeout-ms 4000 --property print.key=true 2>/dev/null \
  | awk -F '\t' -v ref="$1" '$1==ref && $2 ~ /"type"[[:space:]]*:[[:space:]]*"CREDIT_REQUEST_DECIDED"/ {last=$0} END {print last}')
if [[ -z "$record" ]]; then echo "Décision introuvable." >&2; exit 1; fi
printf '%s\n' "$record" | ./kafka-console-producer.sh --bootstrap-server localhost:9092 \
  --topic "$topic" --property parse.key=true
echo "Décision rejouée avec la même clé et le même identifiant."
KAFKA
