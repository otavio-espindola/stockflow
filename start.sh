#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/stockflow"

if ! command -v java >/dev/null 2>&1; then
  echo "Java 17+ nao encontrado. Instale o JDK 17 ou use o devcontainer do repositorio." >&2
  exit 1
fi

# Em alguns clones o bit de execucao do wrapper nao vem do Git.
chmod +x mvnw 2>/dev/null || true

echo "Iniciando StockFlow em http://localhost:8080 (Ctrl+C para parar)"
exec bash ./mvnw spring-boot:run
