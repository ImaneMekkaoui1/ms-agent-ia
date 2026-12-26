#!/usr/bin/env bash
# Vérifications externes sans mot de passe. Le certificat doit être approuvé.
set -euo pipefail
origin=${1:?Indiquer une origine HTTPS sans chemin}
[[ $origin =~ ^https://[a-zA-Z0-9.-]+(:[0-9]+)?$ ]] || exit 2
for attempt in {1..60}; do
  if [[ $(curl -so /dev/null --max-time 5 -w '%{http_code}' "$origin/backend/api/credits" || true) == 401 ]]; then
    break
  fi
  sleep 3
done
curl -fsS --max-time 15 "$origin/" | grep -q '<app-root'
curl -fsS --max-time 15 "$origin/realms/ebank/.well-known/openid-configuration" |
  python3 -c 'import json,sys; assert json.load(sys.stdin)["issuer"] == sys.argv[1]+"/realms/ebank"' "$origin"
check() {
  local response
  response=$(curl -sS --max-time 15 -o /dev/null -w '%{http_code}' "$origin$1")
  printf '%s %s\n' "$response" "$1"
  [[ $response == "$2" ]]
}
check /clients 200
# Un POST sans jeton doit atteindre Spring Security, y compris avec Origin.
code=$(curl -sS --max-time 15 -o /dev/null -w '%{http_code}' -H "Origin: $origin" \
  -H 'Content-Type: application/json' -d '{}' "$origin/backend/api/credits")
printf '%s POST /backend/api/credits\n' "$code"
[[ $code == 401 ]]
for path in api/credits api/notifications api/advisor/credits customers EBANK-SERVICE/accounts EBANK-BOT/chat; do
  check "/backend/$path" 401
done
for path in /admin/ /realms/master /backend/EBANK-SERVICE/mcp /backend/CREDIT-SERVICE/mcp /backend/actuator /eureka/; do
  check "$path" 404
done
