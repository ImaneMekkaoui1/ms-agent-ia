#!/usr/bin/env bash
set -euo pipefail
# Le registre et le cache de la passerelle se remplissent après le démarrage.
for attempt in {1..60}; do
  ready=true
  for endpoint in api/credits api/notifications customers EBANK-SERVICE/accounts EBANK-BOT/chat; do
    code=$(curl -so /dev/null -w '%{http_code}' --max-time 3 "http://localhost:9999/$endpoint" || true)
    [[ $code == 401 ]] || ready=false
  done
  if "$ready"; then exit 0; fi
  sleep 3
done
echo "Les routes protégées de la passerelle ne sont pas toutes disponibles" >&2
exit 1
