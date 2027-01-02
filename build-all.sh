#!/usr/bin/env sh
# Construit le jar de chaque microservice (tests ignores), avant docker compose up --build
set -e
for s in discovery-service config-service customer-service ebank-service analytics-service credit-service releves-service ebank-bot gateway-service; do
  echo "=== $s"
  (cd "$s" && sh ./mvnw -q -DskipTests package)
done
echo "Jars prets. Lancer : docker compose up -d --build"
