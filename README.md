# StockFlow

[![Open in Codespaces](https://github.com/codespaces/badge.svg)](https://codespaces.new/otavio-espindola/stockflow)

Sistema de controle de estoque, com API REST em Java/Spring Boot e interface web em Vue 3.

Este repositório reúne os dois projetos:

| Pasta | Descrição | Stack |
|---|---|---|
| [`stockflow/`](stockflow/) | API REST de controle de estoque | Java 17 + Spring Boot 3.5.3 |
| [`stockflow-web/`](stockflow-web/) | Interface operacional do StockFlow | Vue 3 + TypeScript + Vite + Pinia |

## Demonstração web com Codespaces

Clique em **Open in Codespaces** acima (ou em **Code → Codespaces → Create codespace on main**). O ambiente já vem com Java 17, Node 20 e as dependências do frontend instaladas.

No terminal do Codespaces:

```bash
bash start.sh
```

A porta 8080 é encaminhada automaticamente. Abra a aba **Ports** do VS Code e selecione o link da porta 8080 (ou use a pré-visualização). Entre com:

```text
admin@stockflow.local
admin123
```

O banco padrão é H2 em memória: ao reiniciar, os dados voltam ao estado inicial. Para persistência, configure o perfil `postgres` com as variáveis do [README do backend](stockflow/README.md).

Para alterar a interface e ver no backend integrado:

```bash
cd stockflow-web
npm run build:backend
cd ../stockflow
./mvnw spring-boot:run
```

## Como executar

> No perfil padrão (H2) as credenciais acima funcionam sem configuração extra. Em produção, defina `STOCKFLOW_ADMIN_EMAIL`, `STOCKFLOW_ADMIN_PASSWORD` e `STOCKFLOW_JWT_SECRET` no ambiente; veja o [README do backend](stockflow/README.md).

### Backend

```bash
cd stockflow
./mvnw spring-boot:run
```

A API atende em `http://localhost:8080/api/v1`. Consulte o [README do backend](stockflow/README.md) para o modelo de domínio, regras de negócio e autenticação.

### Frontend

```bash
cd stockflow-web
npm install
npm run dev
```

O frontend consome a API em `http://localhost:8080`. Veja o [README do frontend](stockflow-web/README.md) para mais detalhes.

## Documentação

- [Backend — recursos, arquitetura e regras](stockflow/README.md)
- [Frontend — requisitos e fluxo](stockflow-web/README.md)

## Licença

Consulte os arquivos de cada projeto.
