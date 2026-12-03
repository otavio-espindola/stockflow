#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/stockflow"

if ! command -v java >/dev/null 2>&1; then
  echo "Java 17+ nao encontrado. Instale o JDK 17 ou use o devcontainer do repositorio." >&2
  exit 1
fi

# A instancia pode ja ter sido iniciada pelo Codespaces (postStartCommand).
if (exec 3<>/dev/tcp/127.0.0.1/8080) 2>/dev/null; then
  echo "StockFlow ja esta ouvindo na porta 8080."
  exit 0
fi

# Em alguns clones o bit de execucao do wrapper nao vem do Git.
chmod +x mvnw 2>/dev/null || true

echo "Iniciando StockFlow em http://localhost:8080 (Ctrl+C para parar)"
if [ -n "${CODESPACE_NAME:-}" ]; then
  # Permite a pré-visualização do Codespaces, que roda em um iframe de outra origem.
  export STOCKFLOW_ALLOW_EMBEDDING="${STOCKFLOW_ALLOW_EMBEDDING:-true}"
  dominio="${GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN:-app.github.dev}"
  echo "URL do Codespaces: https://${CODESPACE_NAME}-8080.${dominio}"
fi

exec bash ./mvnw -Dmaven.test.skip=true spring-boot:run
