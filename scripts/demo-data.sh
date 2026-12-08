#!/usr/bin/env bash
# Usage: scripts/demo-data.sh load|remove   (run after the backend has created the tables)
set -euo pipefail
DIR="$(cd "$(dirname "$0")" && pwd)"
ENV_FILE="$DIR/../backend/.env"

case "${1:-}" in
  load)   SQL="$DIR/demo-data.sql" ;;
  remove) SQL="$DIR/demo-data-remove.sql" ;;
  *)      echo "Usage: $0 load|remove" >&2; exit 1 ;;
esac

value() { sed -n "s/^$1=//p" "$ENV_FILE"; }

# MYSQL_PWD keeps the password off the command line.
MYSQL_PWD="$(value DB_PASSWORD)" mysql -h 127.0.0.1 -P "$(value DB_PORT)" -u "$(value DB_USERNAME)" \
  "$(value DB_NAME)" < "$SQL"
echo "Demo data: $1 done."
