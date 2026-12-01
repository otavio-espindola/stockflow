# StockFlow

Sistema de controle de estoque, com API REST em Java/Spring Boot e interface web em Vue 3.

Este repositório reúne os dois projetos:

| Pasta | Descrição | Stack |
|---|---|---|
| [`stockflow/`](stockflow/) | API REST de controle de estoque | Java 17 + Spring Boot 3.5.3 |
| [`stockflow-web/`](stockflow-web/) | Interface operacional do StockFlow | Vue 3 + TypeScript + Vite + Pinia |

## Como executar

> Antes de executar, defina `STOCKFLOW_ADMIN_EMAIL`, `STOCKFLOW_ADMIN_PASSWORD` e `STOCKFLOW_JWT_SECRET` no ambiente. Nenhuma credencial funcional está incluída neste repositório; veja o [README do backend](stockflow/README.md).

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
