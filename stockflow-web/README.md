# StockFlow Web

Interface operacional do **StockFlow**, construída com **Vue 3 + TypeScript + Vite + Pinia**. Consome a API Spring Boot já existente em `../stockflow` e cobre o fluxo real de controle de estoque: catálogo, saldos por depósito, movimentações e administração de acessos.

O visual foi desenhado para uso interno: densidade alta, tipografia compacta, hierarquia discreta e cor usada apenas com significado (verde para saldo saudável, âmbar para reposição, vermelho para saída/erro).

---

## Requisitos

- Node.js 20+ (o projeto foi verificado com Node 24).
- API StockFlow em execução em `http://localhost:8080`.

## Como executar

```bash
# na pasta da API
cd ../stockflow
./mvnw spring-boot:run

# na pasta do frontend
cd ../stockflow-web
npm install
npm run dev
```

Abra `http://localhost:5173`. Esse modo é apenas para desenvolvimento do frontend: o Vite proxya `/api` para a API.

### Uso integrado ao Spring Boot

O build de produção também é incorporado ao backend. Do diretório do frontend:

```bash
npm install
npm run build:backend
```

O comando gera `dist/` e copia seu conteúdo para `../stockflow/src/main/resources/static`. Depois, ao empacotar a API com `./mvnw clean package`, o JAR único serve a interface em `http://localhost:8080` e a API em `/api/v1`.

O botão **Assistente** no cabeçalho abre um painel lateral para tirar dúvidas e consultar dados reais. As perguntas são enviadas a `POST /api/v1/assistant/chat`, sempre com JWT e somente leitura. O histórico fica no `localStorage`, separado por usuário, com limite de 50 mensagens e opção de limpar a conversa. Sem provedor de IA configurado no backend, as respostas vêm diretamente dos dados consultados.

O backend cria um usuário administrador inicial no perfil padrão. As credenciais são definidas pelas variáveis `STOCKFLOW_ADMIN_EMAIL` e `STOCKFLOW_ADMIN_PASSWORD` e **não são publicadas neste repositório**; consulte o README do backend para as configurar.

> O H2 do backend é em memória: ao reiniciar a API, os dados de exemplo e os usuários criados são perdidos.

## Scripts

| Comando | Descrição |
|---|---|
| `npm run dev` | Servidor de desenvolvimento com proxy `/api` para `localhost:8080`. |
| `npm run build` | Checagem de tipos (`vue-tsc`) + build de produção em `dist/`. |
| `npm run build:backend` | Build + cópia de `dist/` para `stockflow/src/main/resources/static`. |
| `npm run preview` | Pré-visualização do build, também com proxy `/api`. |

## Configuração

Copie `.env.example` para `.env.local` quando precisar apontar para outra API.

| Variável | Padrão | Uso |
|---|---|---|
| `VITE_API_URL` | `/api/v1` | Base da API. Em produção sem proxy, use a URL completa (ex.: `https://api.suaempresa.com/api/v1`). |
| `VITE_SWAGGER_URL` | `http://localhost:8080/swagger-ui.html` em dev; `/swagger-ui.html` em produção | Link “API” no topo da aplicação. |

O proxy de desenvolvimento está em `vite.config.ts`: qualquer requisição para `/api` é encaminhada para `http://localhost:8080`.

## Telas

| Rota | Tela | Perfis |
|---|---|---|
| `/login` | Entrada | público |
| `/painel` | Visão geral com KPIs reais, reposição pendente, últimas movimentações e valor por depósito | todos |
| `/produtos` | Catálogo, filtros, criação/edição e ativação/desativação | leitura: todos; escrita: ADMIN/OPERATOR; ativar/desativar: ADMIN |
| `/estoques` | Saldo por produto e depósito, custo médio e exportação CSV | todos |
| `/movimentacoes` | Histórico auditável, filtros, detalhes e registro de entrada/saída/transferência/ajuste | leitura/CSV: todos; escrita: ADMIN/OPERATOR |
| `/categorias` | Cadastro de categorias | leitura: todos; escrita: ADMIN/OPERATOR; ativar/desativar: ADMIN |
| `/fornecedores` | Cadastro de fornecedores | leitura: todos; escrita: ADMIN/OPERATOR; ativar/desativar: ADMIN |
| `/depositos` | Cadastro de depósitos | leitura: todos; escrita: ADMIN/OPERATOR; ativar/desativar: ADMIN |
| `/usuarios` | Criação e listagem de usuários | somente ADMIN |

Rotas administrativas são removidas da navegação para quem não é ADMIN e bloqueadas no guard do roteador. A API também valida todas as permissões — a interface nunca é a única barreira.

### Perfis

- **ADMIN**: acesso completo, incluindo usuários e ativação/desativação de cadastros.
- **OPERATOR**: leitura geral, cadastros e movimentações.
- **VIEWER**: somente leitura e exportações. Nenhum botão de escrita é renderizado.

## Decisões de interface

- Tokens de tema em `src/style.css` (Tailwind CSS 4): canvas off-white, superfícies brancas, bordas de 1px, verde profundo como acento.
- Tabelas compactas (13px) com cabeçalhos em caixa alta de 10,5px; SKUs e códigos em JetBrains Mono.
- Formulários em drawer lateral; confirmações destrutivas em diálogo próprio; avisos em toasts.
- A busca textual é submetida com **Enter**; filtros de seleção, status e datas são aplicados imediatamente.
- Estados de carregamento, vazio e erro são explícitos — sem dados fictícios, KPIs falsos ou skeletons decorativos.
- Erros da API são exibidos a partir do `ProblemDetail` (RFC 9457), incluindo o mapa `errors` de validação e mensagens de regra de negócio (HTTP 422).

## Estrutura

```text
src/
  components/   AppShell, Assistente, Drawer, ConfirmDialog, tabela, paginação, toasts…
  lib/          cliente axios, formatação pt-BR, toasts
  router/       rotas e guards de autenticação/perfil
  stores/       Pinia: auth, assistente, catálogo, produtos, estoques, movimentações, cadastros, usuários
  types/        contratos da API
  views/        Login, Painel, Produtos, Estoques, Movimentações, cadastros, Usuários, 404
```

## Integração com a API

- JWT armazenado em `localStorage` (`stockflow.token`) e enviado por interceptor axios.
- Em `401`, a sessão é encerrada e o usuário volta ao login com aviso de expiração.
- Paginação, filtros e ordenação seguem os parâmetros do backend (`page`, `size`, `sort`, `q`, `active`, `lowStock`, `type`, `from`, `to`).
- Exportações CSV chamam `/reports/stock.csv` e `/reports/movements.csv` como blob autenticado, preservando os filtros ativos.

## Build de produção

```bash
npm run build
```

A forma recomendada é `npm run build:backend`: o Spring Boot serve `dist/` na raiz com fallback de SPA e mantém a API em `/api/v1` no mesmo origin.

Se o frontend for publicado separadamente, sirva `dist/` com fallback de SPA para `index.html` (o roteador usa history mode) e defina `VITE_API_URL` no momento do build ou configure um proxy reverso para `/api`.

## Limitações conhecidas

- A API atual não expõe edição nem desativação de usuários; a tela de Usuários permite apenas criação e listagem.
- O painel agrega saldos no cliente a partir de `/stocks`; para bases muito grandes, o ideal é um endpoint de sumário no backend.
- Não há testes E2E automatizados nesta versão; o fluxo foi validado manualmente contra a API real.
