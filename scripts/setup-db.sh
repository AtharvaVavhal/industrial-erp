#!/usr/bin/env bash
# Creates the local database and a least-privilege app user, then writes backend/.env.
# Run in an interactive terminal: MySQL prompts for the admin password.
set -euo pipefail

ENV_FILE="$(cd "$(dirname "$0")/.." && pwd)/backend/.env"
DB_NAME=industrial_erp
DB_USER=erp_app
ADMIN_USER="${MYSQL_ADMIN_USER:-root}"

if [[ -e "$ENV_FILE" ]]; then
  echo "$ENV_FILE already exists; remove it first if you want a new password." >&2
  exit 1
fi

DB_PASSWORD="Erp_$(openssl rand -hex 18)"
ADMIN_PASSWORD="Erp_$(openssl rand -hex 12)"
VIEWER_PASSWORD="Erp_$(openssl rand -hex 12)"

mysql -h 127.0.0.1 -u "$ADMIN_USER" -p <<SQL
CREATE DATABASE IF NOT EXISTS ${DB_NAME} CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
ALTER USER '${DB_USER}'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
GRANT ALL PRIVILEGES ON ${DB_NAME}.* TO '${DB_USER}'@'localhost';
SQL

umask 077
cat > "$ENV_FILE" <<ENV
DB_HOST=localhost
DB_PORT=3306
DB_NAME=${DB_NAME}
DB_USERNAME=${DB_USER}
DB_PASSWORD=${DB_PASSWORD}
SERVER_PORT=8080
ADMIN_USERNAME=admin
ADMIN_PASSWORD=${ADMIN_PASSWORD}
VIEWER_USERNAME=viewer
VIEWER_PASSWORD=${VIEWER_PASSWORD}
ENV
echo "Database ready. Wrote $ENV_FILE (it holds the admin and viewer sign-in passwords)."
