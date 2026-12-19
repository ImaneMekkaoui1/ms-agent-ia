#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ ! -f .env ]]; then
  echo "Exécutez scripts/init-env.sh puis docker compose up -d." >&2
  exit 1
fi
source .env
mkdir -p .local
export KEYCLOAK_ISSUER KAFKA_BOOTSTRAP_SERVERS
services=(discovery-service gateway-service customer-service ebank-service credit-service notification-service ebank-bot)
if (( $# )); then services=("$@"); fi
pids=()
stop() {
  for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null || true; done
}
trap stop EXIT
trap 'exit 130' INT TERM
for service in "${services[@]}"; do
  case "$service" in
    discovery-service|gateway-service|customer-service|ebank-service|credit-service|notification-service|ebank-bot) ;;
    *) echo "Service inconnu $service" >&2; exit 1 ;;
  esac
  jar="$service/target/$service-0.0.1-SNAPSHOT.jar"
  [[ -f "$jar" ]] || { echo "Compilez avec ./mvnw -f services.xml package" >&2; exit 1; }
  (
    case "$service" in
      ebank-service) export BANK_CLIENT_SECRET ;;
      ebank-bot) export BOT_CLIENT_SECRET TELEGRAM_ENABLED TELEGRAM_USERNAME TELEGRAM_TOKEN CREDIT_MCP_URL
        export SPRING_PROFILES_ACTIVE GEMINI_API_KEY GEMINI_MODEL DISCORD_TOKEN ;;
    esac
    exec java -Xmx384m -jar "$jar"
  ) > ".local/$service.log" 2>&1 &
  pid=$!
  pids+=("$pid")
  echo "$service (PID $pid) → .local/$service.log"
  case "$service" in
    discovery-service) port=8761 ;;
    gateway-service) port=9999 ;;
    customer-service) port=8056 ;;
    ebank-service) port=8057 ;;
    ebank-bot) port=8058 ;;
    credit-service) port=8059 ;;
    notification-service) port=8060 ;;
  esac
  ready=false
  for i in {1..90}; do
    if ! kill -0 "$pid" 2>/dev/null; then echo "Échec de $service" >&2; exit 1; fi
    if curl -s -o /dev/null --max-time 2 "http://localhost:$port/"; then ready=true; break; fi
    sleep 1
  done
  if ! "$ready"; then echo "Délai dépassé pour $service" >&2; exit 1; fi
done
if [[ " ${services[*]} " == *" gateway-service "* && " ${services[*]} " == *" credit-service "* ]]; then
  echo "Enregistrement des routes Eureka…"
  for i in {1..90}; do
    if [[ "$(curl -s -o /dev/null -w '%{http_code}' --max-time 2 http://localhost:9999/api/credits)" == 401 ]]; then break; fi
    sleep 1
  done
fi
echo 'Services lancés. Ctrl+C pour arrêter.'
wait
