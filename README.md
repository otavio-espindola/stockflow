# StockFlow

> **Banco de dados:** a demonstração usa **H2 em memória** apenas para facilitar a avaliação — os dados são recriados a cada reinício. Para uso real, o projeto suporta **PostgreSQL** pelo perfil `postgres` (veja o [README do backend](stockflow/README.md)).

[![Open in Codespaces](https://github.com/codespaces/badge.svg)](https://codespaces.new/otavio-espindola/stockflow)

Sistema de controle de estoque, com API REST em Java/Spring Boot e interface web em Vue 3.

Este repositório reúne os dois projetos:

| Pasta | Descrição | Stack |
|---|---|---|
| [`stockflow/`](stockflow/) | API REST de controle de estoque | Java 17 + Spring Boot 3.5.3 |
| [`stockflow-web/`](stockflow-web/) | Interface operacional do StockFlow | Vue 3 + TypeScript + Vite + Pinia |

## Demonstração web com Codespaces

Clique em **Open in Codespaces** acima (ou em **Code → Codespaces → Create codespace on main**). O ambiente já vem com Java 17, Node 20 e as dependências do frontend instaladas.

O Codespaces inicia a aplicação sozinho e abre a pré-visualização da porta 8080 quando ela fica disponível. A primeira execução baixa o Maven e as dependências, então pode levar alguns minutos. Acompanhe o log com:

```bash
tail -f /tmp/stockflow.log
```

Se preferir iniciar manualmente (ou se o processo tiver sido encerrado), rode:

```bash
bash start.sh
```

A porta 8080 é encaminhada automaticamente. Se a pré-visualização do editor ficar em branco, use a aba **Ports → 8080 → Open in Browser** (ou o ícone de globo). Entre com:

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

### Se a demonstração não abrir

| Sintoma | Causa provável | O que fazer |
|---|---|---|
| O botão **Open in Codespaces** não aparece | Codespaces desabilitado na conta ou no repositório | Ative em **Settings → Codespaces** e confira o limite de uso da conta |
| `./mvnw: Permission denied` | Bit de execução perdido no clone | Rode `bash start.sh`; ele ajusta a permissão. Em Codespace antigo, rode `git pull` antes |
| A porta 8080 não abre | Aplicação ainda iniciando ou terminou com erro | Veja `tail -f /tmp/stockflow.log` e aguarde `Started StockFlowApplication`; depois abra **Ports → 8080** |
| A pré-visualização do editor fica em branco | iframe bloqueado ou app parado | Abra **Ports → 8080 → Open in Browser**; em Codespace antigo, rode **Codespaces: Rebuild Container** para aplicar o novo `devcontainer.json` |
| Tela branca ou erros de API | Frontend embutido desatualizado | Rode `cd stockflow-web && npm run build:backend`, depois reinicie o backend |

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

Distribuído sob a licença [MIT](LICENSE).
