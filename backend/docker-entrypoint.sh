#!/bin/sh
set -eu

CA_FILE="${TIDB_CA_FILE:-/etc/secrets/tidb-ca.pem}"
TRUSTSTORE="/tmp/tidb-truststore.p12"
STOREPASS="workboard-ca-store"

if [ ! -f "$CA_FILE" ]; then
  echo "ERROR: TiDB CA certificate not found at $CA_FILE"
  exit 1
fi

keytool -importcert -noprompt -trustcacerts \
  -alias tidb-ca \
  -file "$CA_FILE" \
  -keystore "$TRUSTSTORE" \
  -storetype PKCS12 \
  -storepass "$STOREPASS"

exec java \
  -Djavax.net.ssl.trustStore="$TRUSTSTORE" \
  -Djavax.net.ssl.trustStorePassword="$STOREPASS" \
  -Djavax.net.ssl.trustStoreType=PKCS12 \
  -jar /app/app.jar
