#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
umask 077
set -C
while IFS= read -r line; do
  case "$line" in
    *_PASSWORD=|*_CLIENT_SECRET=) printf '%s%s\n' "$line" "$(openssl rand -hex 24)" ;;
    *) printf '%s\n' "$line" ;;
  esac
done < .env.example > .env
