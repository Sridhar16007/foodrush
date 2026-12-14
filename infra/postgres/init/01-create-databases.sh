#!/bin/sh
set -e

create_db() {
  db="$1"
  user="$2"
  pass="$3"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<EOSQL
CREATE USER $user WITH PASSWORD '$pass';
CREATE DATABASE $db OWNER $user;
EOSQL
}

create_db identity_db     identity_svc     "$IDENTITY_DB_PASSWORD"
create_db catalog_db      catalog_svc      "$CATALOG_DB_PASSWORD"
create_db order_db        order_svc        "$ORDER_DB_PASSWORD"
create_db payment_db      payment_svc      "$PAYMENT_DB_PASSWORD"
create_db delivery_db     delivery_svc     "$DELIVERY_DB_PASSWORD"
create_db notification_db notification_svc "$NOTIFICATION_DB_PASSWORD"
