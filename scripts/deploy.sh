#!/usr/bin/env bash
# Exécuté sur une VM disposant de Docker Compose v2 et des JAR produits par Maven.
set -euo pipefail
cd "$(dirname "$0")/.."
env_file=${EBANK_ENV:-.env}
[[ -r "$env_file" ]] || { echo "Fichier de configuration absent sur la VM" >&2; exit 1; }
domain=$(sed -n 's/^DOMAIN=//p' "$env_file")
[[ "$domain" =~ ^[a-zA-Z0-9.-]+$ ]] || { echo "DOMAIN invalide" >&2; exit 1; }
compose=(docker compose -p ebank-cloud --env-file "$env_file" -f compose.yaml -f compose.cloud.yaml --profile stack)
"${compose[@]}" config --quiet
"${compose[@]}" up -d --build --wait --wait-timeout 480
./scripts/check-public.sh "https://$domain"
