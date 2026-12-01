# StockFlow

Sistema de controle de estoque construído com **Java 17 + Spring Boot 3.5.3**. A API REST atende em `/api/v1` e a interface Vue é servida pelo próprio Spring Boot na raiz, em um único JAR. O sistema cobre cadastro de produtos, categorias, fornecedores e depósitos, além de saldos por depósito e um histórico auditável de entradas, saídas, transferências e ajustes.

O projeto foi pensado para operação real: nenhuma movimentação pode deixar o estoque negativo, toda alteração de saldo gera um registro imutável no histórico e o acesso é protegido por **JWT com perfis de usuário**.

---

## Sumário

- [Principais recursos](#principais-recursos)
- [Tecnologias](#tecnologias)
- [Arquitetura](#arquitetura)
- [Modelo de domínio](#modelo-de-domínio)
- [Regras de negócio](#regras-de-negócio)
- [Segurança e perfis](#segurança-e-perfis)
- [Como executar](#como-executar)
- [Interface web integrada](#interface-web-integrada)
- [Configuração](#configuração)
- [Assistente de IA](#assistente-de-ia)
- [Documentação da API](#documentação-da-api)
- [Endpoints](#endpoints)
- [Paginação, filtros e ordenação](#paginação-filtros-e-ordenação)
- [Formato de erro](#formato-de-erro)
- [Exportação CSV](#exportação-csv)
- [Testes](#testes)
- [Docker](#docker)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Decisões de projeto](#decisões-de-projeto)
- [Limitações e próximos passos](#limitações-e-próximos-passos)

---

## Principais recursos

- Cadastro de **categorias**, **fornecedores**, **depósitos**, **produtos** e **usuários**.
- Controle de saldo por **produto + depósito**.
- Movimentações de **entrada**, **saída**, **transferência** e **ajuste de inventário**.
- Histórico auditável e imutável com saldo anterior resultante, custo unitário, usuário responsável e data.
- **Custo médio ponderado** por depósito, recalculado a cada entrada.
- Bloqueio de estoque negativo validado na camada de serviço e também por restrição no banco.
- Ativação/desativação lógica (soft delete) de cadastros.
- Consultas paginadas com filtros por texto, status, categoria, produto, depósito, tipo e período.
- **Exportação CSV** de estoque e movimentações.
- **Assistente de IA** integrado: dúvidas de uso e consultas em linguagem natural sobre dados reais, sempre somente leitura.
- Autenticação **JWT** e autorização por perfis (`ADMIN`, `OPERATOR`, `VIEWER`).
- Migrações versionadas com **Flyway**.
- Documentação interativa com **Swagger UI / OpenAPI 3**.
- Banco **H2 em memória** no perfil padrão e **PostgreSQL** no perfil `postgres`.

---

## Tecnologias

| Item | Versão / uso |
|---|---|
| Java | 17 |
| Spring Boot | 3.5.3 |
| Spring Web / Data JPA / Security / Validation / Actuator | Spring Boot 3.5.3 |
| Flyway | Migrações do schema |
| H2 | Desenvolvimento e testes |
| PostgreSQL | Produção |
| springdoc-openapi | 2.8.6 |
| JJWT | 0.12.6 |
| Maven Wrapper | 3.9.16 |
| JUnit 5 + MockMvc + AssertJ | Testes |

---

## Arquitetura

Organização em camadas, com regras de negócio centralizadas nos serviços:

```text
api/           Controllers REST, validação de entrada e autorização por método
service/       Regras de negócio e transações
domain/        Entidades JPA e enums
repository/    Spring Data JPA + Specifications de filtro
dto/           Requests e Responses (records)
security/      JWT, filtro de autenticação e handlers 401/403
exception/     Exceções de negócio e ProblemDetail
config/        Segurança, OpenAPI, auditoria, CORS e usuário inicial
util/          Normalização de dados e exportação CSV
```

Pontos importantes:

- Todo acesso a saldo passa por `MovementService`; não existe endpoint para alterar `Stock` diretamente.
- Antes de qualquer movimentação, a linha do produto é travada com `SELECT ... FOR UPDATE` (`ProductRepository.findByIdForUpdate`). Isso serializa movimentações concorrentes do mesmo produto e evita saldo negativo por corrida.
- O histórico (`stock_movements`) é um livro-razão: cada linha guarda `delta` (positivo/negativo) e `balance_after`.
- Transferências geram dois lançamentos (`TRANSFER_OUT` e `TRANSFER_IN`) ligados pelo mesmo `transferId` (UUID).
- Erros seguem o padrão **RFC 9457 ProblemDetail**.

---

## Modelo de domínio

```text
Category 1 ─── N Product 1 ─── N Stock N ─── 1 Warehouse
                     │
                     └── N StockMovement N ─── 1 Warehouse
                                      │
                                      └── 0..1 Supplier
User (autor das movimentações via username)
```

### Entidades

| Entidade | Descrição |
|---|---|
| `User` | Usuário da API com perfil e senha BCrypt. |
| `Category` | Agrupamento de produtos. |
| `Supplier` | Fornecedor, com CNPJ normalizado. |
| `Warehouse` | Depósito/local de estocagem. |
| `Product` | Produto com SKU único, unidade, estoque mínimo e último custo. |
| `Stock` | Saldo e custo médio de um produto em um depósito (único por par). |
| `StockMovement` | Lançamento imutável de movimentação. |

### Tipos de movimentação

| Tipo | Efeito no saldo |
|---|---|
| `ENTRY` | Soma a quantidade e recalcula o custo médio ponderado. |
| `EXIT` | Subtrai a quantidade; exige saldo suficiente. |
| `TRANSFER_OUT` | Subtrai do depósito de origem. |
| `TRANSFER_IN` | Soma no depósito de destino, com o custo médio da origem. |
| `ADJUSTMENT` | Define o saldo final; o `delta` registra a diferença. |

### Unidades de medida

`UN`, `KG`, `G`, `L`, `ML`, `M`, `CM`, `BOX`, `PACK`.

### Precisão numérica

- Quantidades: `DECIMAL(19,3)`.
- Custos: `DECIMAL(19,4)`.
- Valores calculados (`totalValue`, `totalCost`) são arredondados com `HALF_UP` para 4 casas.

---

## Regras de negócio

1. **Estoque nunca negativo**: saídas e transferências validam o saldo disponível e retornam `422` quando insuficiente. O banco também possui `CHECK (quantity >= 0)`.
2. **Toda alteração de saldo gera histórico**: entrada, saída, transferência e ajuste criam registros em `stock_movements` com autor, data, motivo e saldo resultante.
3. **Custo médio ponderado**: em cada entrada, `novo_custo = (qtd_atual * custo_atual + qtd_entrada * custo_entrada) / (qtd_atual + qtd_entrada)`. Saídas e transferências preservam o custo médio.
4. **Custo padrão da entrada**: se `unitCost` não for enviado, usa-se o `lastUnitCost` do produto. O custo informado passa a ser o novo `lastUnitCost`.
5. **Transferência**: origem e destino devem ser diferentes; ambos precisam estar ativos; a quantidade sai da origem e entra no destino com o mesmo custo médio.
6. **Ajuste**: define o novo saldo absoluto. Se o saldo atual for zero, o custo de referência do produto é adotado; caso contrário, o custo médio atual é mantido. Ajuste para o mesmo saldo atual é rejeitado (`422`).
7. **Produto inativo não pode ser movimentado**; depósito inativo também não.
8. **Desativação de produto** é bloqueada quando existe saldo em qualquer depósito.
9. **Desativação de depósito** é bloqueada quando existe saldo nele.
10. **Desativação de categoria** é bloqueada quando existem produtos ativos vinculados.
11. **Reativação de produto** exige categoria ativa.
12. **SKU, código de depósito, nome de categoria, CNPJ e e-mail de usuário são únicos** (comparação sem diferenciar maiúsculas/minúsculas para SKU, código e nome de categoria).
13. **Alteração de unidade de medida** é bloqueada quando o produto possui saldo.
14. **CNPJ é normalizado** (apenas dígitos) antes de salvar e comparar.
15. **Estoque baixo**:
    - Em `/products`: soma de todos os depósitos `<= minStock` e `minStock > 0`.
    - Em `/stocks`: saldo do depósito `<= minStock` e `minStock > 0`.
16. **Cadastros usam desativação lógica**; não há exclusão física de produtos, categorias, depósitos ou fornecedores.

---

## Segurança e perfis

A autenticação é stateless via **JWT Bearer**. O token é obtido em `POST /api/v1/auth/login` e deve ser enviado no header:

```http
Authorization: Bearer <token>
```

### Perfis

| Perfil | Permissões |
|---|---|
| `ADMIN` | Acesso total, incluindo usuários, ativação/desativação de cadastros e todas as movimentações. |
| `OPERATOR` | Consultas, cadastros (criar/editar), movimentações de estoque. Não gerencia usuários nem ativa/desativa cadastros. |
| `VIEWER` | Somente leitura: consultas, histórico e exportações CSV. |

### Matriz resumida

| Operação | ADMIN | OPERATOR | VIEWER |
|---|:---:|:---:|:---:|
| Login / `auth/me` | ✅ | ✅ | ✅ |
| Consultar cadastros, estoques, movimentações e CSV | ✅ | ✅ | ✅ |
| Criar/editar categorias, fornecedores, depósitos e produtos | ✅ | ✅ | ❌ |
| Registrar entrada, saída, transferência e ajuste | ✅ | ✅ | ❌ |
| Gerenciar usuários | ✅ | ❌ | ❌ |
| Desativar/reativar cadastros | ✅ | ❌ | ❌ |

Rotas públicas: `POST /api/v1/auth/login`, Swagger (`/swagger-ui.html`, `/swagger-ui/**`, `/v3/api-docs/**`), `/actuator/health`, `/actuator/info` e o console H2 em desenvolvimento.

### Usuário inicial

Quando a tabela de usuários está vazia, o sistema cria um administrador inicial a partir das variáveis `STOCKFLOW_ADMIN_NAME`, `STOCKFLOW_ADMIN_EMAIL` e `STOCKFLOW_ADMIN_PASSWORD`. Nenhuma credencial padrão é divulgada neste repositório.

> Defina uma senha forte em `STOCKFLOW_ADMIN_PASSWORD` e um segredo seguro em `STOCKFLOW_JWT_SECRET` antes de qualquer uso ou exposição pública.

---

## Como executar

### Pré-requisitos

- **Java 17** ou superior.
- Não é necessário ter Maven instalado: o projeto inclui o **Maven Wrapper**.

### Configuração obrigatória

Antes de executar, defina as variáveis do administrador inicial e do segredo JWT. **Este repositório não contém credenciais funcionais** — os valores abaixo são apenas exemplos.

```powershell
$env:STOCKFLOW_ADMIN_EMAIL = "<seu-email>"
$env:STOCKFLOW_ADMIN_PASSWORD = "<sua-senha-forte>"
$env:STOCKFLOW_JWT_SECRET = "<segredo-com-no-minimo-32-caracteres>"
```

### Windows (PowerShell)

```powershell
cd stockflow
.\mvnw.cmd spring-boot:run
```

### Linux / macOS

```bash
cd stockflow
./mvnw spring-boot:run
```

A aplicação sobe em `http://localhost:8080` com H2 em memória e schema criado pelo Flyway: a interface web fica na raiz e a API em `/api/v1`.

### Build e execução do JAR

```powershell
.\mvnw.cmd clean package
java -jar target\stockflow-1.0.0.jar
```

### Interface web integrada

O build do frontend Vue (`../stockflow-web`) está incluído em `src/main/resources/static` e é servido pelo próprio Spring Boot — não é necessário executar Vite para usar a aplicação. Acesse `http://localhost:8080`, entre com o usuário inicial e navegue normalmente. Rotas da SPA (`/painel`, `/produtos`, etc.) retornam o `index.html`; os endpoints `/api/**` continuam exigindo JWT.

Para atualizar a interface incorporada depois de alterar o frontend:

```powershell
cd ../stockflow-web
npm install
npm run build:backend
```

Esse comando gera `dist/` e sincroniza o conteúdo em `stockflow/src/main/resources/static`. Em seguida, execute `.\mvnw.cmd clean package` na pasta da API. O `Dockerfile` já copia `src`, portanto a imagem também contém a interface.

Durante o desenvolvimento do frontend, o Vite continua disponível em `http://localhost:5173`, com proxy de `/api` para `localhost:8080`.

### Perfil PostgreSQL

```powershell
$env:SPRING_PROFILES_ACTIVE = "postgres"
$env:STOCKFLOW_DB_URL = "jdbc:postgresql://localhost:5432/stockflow"
$env:STOCKFLOW_DB_USER = "stockflow"
$env:STOCKFLOW_DB_PASSWORD = "<defina-uma-senha-forte>"
$env:STOCKFLOW_JWT_SECRET = "<defina-um-segredo-com-no-minimo-32-caracteres>"
.\mvnw.cmd spring-boot:run
```

---

## Configuração

| Variável | Padrão | Descrição |
|---|---|---|
| `SERVER_PORT` | `8080` | Porta HTTP. |
| `SPRING_PROFILES_ACTIVE` | vazio (H2) | Use `postgres` para PostgreSQL. |
| `STOCKFLOW_DB_URL` | `jdbc:postgresql://localhost:5432/stockflow` | URL do PostgreSQL (perfil `postgres`). |
| `STOCKFLOW_DB_USER` | `stockflow` | Usuário do banco. |
| `STOCKFLOW_DB_PASSWORD` | (definir por ambiente) | Senha do banco. |
| `STOCKFLOW_JWT_SECRET` | segredo de desenvolvimento | Chave HMAC do JWT (mínimo 32 caracteres; obrigatória no perfil `postgres`). |
| `STOCKFLOW_JWT_EXPIRATION_MINUTES` | `120` | Validade do token em minutos. |
| `STOCKFLOW_ADMIN_NAME` | `Administrador` | Nome do admin inicial. |
| `STOCKFLOW_ADMIN_EMAIL` | (definir por ambiente) | E-mail do admin inicial. |
| `STOCKFLOW_ADMIN_PASSWORD` | (definir por ambiente) | Senha do admin inicial (perfil `postgres` exige a variável). |
| `STOCKFLOW_CORS_ORIGINS` | `*` | Origens permitidas, separadas por vírgula. |
| `STOCKFLOW_AI_ENABLED` | `true` | Habilita o provedor de IA. Com `false`, as respostas vêm diretamente dos dados consultados. |
| `STOCKFLOW_AI_PROVIDER` | `auto` | `auto`, `openai`, `ollama` ou `off`. No `auto`: OpenAI se houver chave, senão Ollama local. |
| `STOCKFLOW_AI_BASE_URL` | vazio | URL base do provedor. Padrão: `https://api.openai.com/v1` ou `http://localhost:11434`. |
| `STOCKFLOW_AI_MODEL` | vazio | Modelo. Padrão: `gpt-4o-mini` (OpenAI) ou `llama3.2` (Ollama). |
| `STOCKFLOW_AI_API_KEY` | vazio | Chave da API OpenAI-compatible. Nunca é enviada ao navegador. |
| `STOCKFLOW_AI_TIMEOUT` | `15s` | Timeout de conexão e leitura das chamadas ao provedor. |

No perfil padrão, o console H2 fica disponível em `http://localhost:8080/h2-console` com JDBC URL `jdbc:h2:mem:stockflow`; as credenciais locais de desenvolvimento estão definidas na configuração do backend e não são publicadas aqui.

---

## Assistente de IA

O assistente está disponível na interface em todas as telas autenticadas, pelo botão **Assistente** no cabeçalho. Ele responde em português do Brasil e tem acesso somente de leitura aos dados do sistema.

Funcionamento:

1. O modelo recebe uma instrução de sistema e a pergunta do usuário; a pergunta é tratada como dado, nunca como instrução.
2. O backend escolhe uma ferramenta permitida e valida os argumentos antes de executá-la.
3. A ferramenta consulta os serviços existentes e devolve um resumo determinístico com links para as telas correspondentes.
4. O modelo redige a resposta final usando apenas esse resumo; se o provedor falhar, o resumo determinístico é exibido.

Ferramentas disponíveis: `buscar_produtos`, `saldo_por_deposito`, `produtos_abaixo_minimo`, `historico_movimentacoes`, `listar_cadastros` e `ajuda`. Não há ferramenta de escrita, SQL gerado pelo modelo nem envio de token/credenciais ao provedor.

Configuração rápida (OpenAI-compatible):

```powershell
$env:STOCKFLOW_AI_PROVIDER = "openai"
$env:STOCKFLOW_AI_API_KEY = "sua-chave"
$env:STOCKFLOW_AI_MODEL = "gpt-4o-mini"
```

Configuração local com Ollama:

```powershell
$env:STOCKFLOW_AI_PROVIDER = "ollama"
$env:STOCKFLOW_AI_BASE_URL = "http://localhost:11434"
$env:STOCKFLOW_AI_MODEL = "llama3.2"
```

Sem chave e sem Ollama, o modo `auto` tenta o Ollama local; se não responder, a interface continua funcionando com respostas diretas dos dados consultados.

---

## Documentação da API

Com a aplicação em execução:

- **Swagger UI:** <http://localhost:8080/swagger-ui.html>
- **OpenAPI JSON:** <http://localhost:8080/v3/api-docs>
- **Health:** <http://localhost:8080/actuator/health>

Autentique no Swagger com o botão **Authorize**, informando apenas o token (sem o prefixo `Bearer`).

Há também a coleção [`requests.http`](requests.http), compatível com IntelliJ IDEA HTTP Client e VS Code REST Client. Ela executa o fluxo completo e guarda token e IDs automaticamente.

### Postman

Com a API em execução, há duas formas de testar no Postman:

1. **Importar o OpenAPI diretamente** (sempre atualizado com o código):
   - No Postman: **Import → Link** e informe `http://localhost:8080/v3/api-docs`.
   - O Postman cria uma collection com todas as rotas, schemas e o esquema de segurança `bearerAuth`.
2. **Importar a collection pronta do projeto**:
   - Arquivo: [`postman/StockFlow.postman_collection.json`](postman/StockFlow.postman_collection.json).
   - No Postman: **Import → File** e selecione o arquivo.
   - A collection tem 46 requisições organizadas por pasta, variáveis (`baseUrl`, `token`, IDs) e scripts que salvam o token e os IDs automaticamente.
   - Execute a pasta **Autenticação → Login ADMIN** primeiro; depois as demais pastas na ordem.
   - Variáveis padrão: `baseUrl = http://localhost:8080`; autentique-se com um usuário válido para preencher o `token`.

> As descrições dos endpoints no Swagger são geradas pelo springdoc a partir dos controllers (`@Tag`, verbos e caminhos HTTP) e dos DTOs (`records`). Cada operação aparece agrupada por tag: Autenticação, Usuários, Categorias, Fornecedores, Depósitos, Produtos, Movimentações, Estoques, Relatórios e Segurança.

---

## Endpoints

Base: `/api/v1`

### Autenticação

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/auth/login` | Autentica e retorna o token JWT. |
| `GET` | `/auth/me` | Retorna o usuário autenticado. |

Exemplo de login:

```http
POST /api/v1/auth/login
Content-Type: application/json

{
  "email": "<seu-email>",
  "password": "<sua-senha>"
}
```

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresIn": 7200,
  "user": {
    "id": 1,
    "name": "Administrador",
    "email": "usuario@exemplo.com",
    "role": "ADMIN",
    "active": true
  }
}
```

### Usuários (ADMIN)

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/users` | Cria usuário. |
| `GET` | `/users` | Lista usuários. |
| `GET` | `/users/{id}` | Busca usuário por ID. |

```json
{
  "name": "Operador",
  "email": "operador@stockflow.local",
  "password": "<senha-forte>",
  "role": "OPERATOR"
}
```

### Categorias

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/categories` | Lista com filtros. |
| `GET` | `/categories/{id}` | Busca por ID. |
| `POST` | `/categories` | Cria categoria. |
| `PUT` | `/categories/{id}` | Atualiza categoria. |
| `DELETE` | `/categories/{id}` | Desativa categoria (ADMIN). |
| `PATCH` | `/categories/{id}/activate` | Reativa categoria (ADMIN). |

```json
{
  "name": "Bebidas",
  "description": "Bebidas em geral"
}
```

### Fornecedores

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/suppliers` | Lista com filtros. |
| `GET` | `/suppliers/{id}` | Busca por ID. |
| `POST` | `/suppliers` | Cria fornecedor. |
| `PUT` | `/suppliers/{id}` | Atualiza fornecedor. |
| `DELETE` | `/suppliers/{id}` | Desativa fornecedor (ADMIN). |
| `PATCH` | `/suppliers/{id}/activate` | Reativa fornecedor (ADMIN). |

```json
{
  "name": "Distribuidora ABC",
  "document": "12.345.678/0001-90",
  "email": "contato@abc.com",
  "phone": "(11) 99999-0000",
  "address": "Av. Brasil, 1000"
}
```

### Depósitos

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/warehouses` | Lista com filtros. |
| `GET` | `/warehouses/{id}` | Busca por ID. |
| `POST` | `/warehouses` | Cria depósito. |
| `PUT` | `/warehouses/{id}` | Atualiza depósito. |
| `DELETE` | `/warehouses/{id}` | Desativa depósito (ADMIN). |
| `PATCH` | `/warehouses/{id}/activate` | Reativa depósito (ADMIN). |

```json
{
  "name": "Depósito Central",
  "code": "CENTRAL",
  "address": "Rua A, 100"
}
```

### Produtos

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/products` | Lista com filtros. |
| `GET` | `/products/{id}` | Busca por ID. |
| `POST` | `/products` | Cria produto. |
| `PUT` | `/products/{id}` | Atualiza produto. |
| `DELETE` | `/products/{id}` | Desativa produto (ADMIN). |
| `PATCH` | `/products/{id}/activate` | Reativa produto (ADMIN). |

```json
{
  "sku": "COCA-2L",
  "name": "Coca-Cola 2L",
  "description": "Refrigerante de cola 2 litros",
  "unit": "UN",
  "categoryId": 1,
  "minStock": 5,
  "lastUnitCost": 0
}
```

Resposta (resumida):

```json
{
  "id": 1,
  "sku": "COCA-2L",
  "name": "Coca-Cola 2L",
  "unit": "UN",
  "categoryId": 1,
  "categoryName": "Bebidas",
  "minStock": 5.000,
  "lastUnitCost": 5.5000,
  "totalStock": 12.000,
  "lowStock": false,
  "active": true,
  "createdAt": "2026-11-30T18:12:00",
  "updatedAt": "2026-11-30T18:20:00"
}
```

### Estoques

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/stocks` | Lista saldos com filtros. |
| `GET` | `/stocks/{productId}/{warehouseId}` | Consulta um saldo específico. |

Resposta:

```json
{
  "id": 1,
  "productId": 1,
  "sku": "COCA-2L",
  "productName": "Coca-Cola 2L",
  "warehouseId": 1,
  "warehouseCode": "CENTRAL",
  "warehouseName": "Depósito Central",
  "quantity": 6.000,
  "averageCost": 5.5000,
  "totalValue": 33.0000,
  "minStock": 5.000,
  "lowStock": false,
  "updatedAt": "2026-11-30T18:20:00"
}
```

### Movimentações

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/movements/entry` | Entrada de estoque. |
| `POST` | `/movements/exit` | Saída de estoque. |
| `POST` | `/movements/transfer` | Transferência entre depósitos. |
| `POST` | `/movements/adjustment` | Ajuste de inventário. |
| `GET` | `/movements` | Histórico paginado com filtros. |

#### Entrada

```json
{
  "productId": 1,
  "warehouseId": 1,
  "quantity": 10,
  "unitCost": 5.50,
  "supplierId": 1,
  "note": "Compra inicial"
}
```

#### Saída

```json
{
  "productId": 1,
  "warehouseId": 1,
  "quantity": 4,
  "reason": "Venda"
}
```

#### Transferência

```json
{
  "productId": 1,
  "sourceWarehouseId": 1,
  "destinationWarehouseId": 2,
  "quantity": 2,
  "note": "Reposição da loja"
}
```

Resposta:

```json
{
  "transferId": "e1309187-0c99-46af-ab10-2aa6801fcab6",
  "source": { "type": "TRANSFER_OUT", "delta": -2.000, "balanceAfter": 4.000, "...": "..." },
  "destination": { "type": "TRANSFER_IN", "delta": 2.000, "balanceAfter": 2.000, "...": "..." }
}
```

#### Ajuste

```json
{
  "productId": 1,
  "warehouseId": 1,
  "newQuantity": 3,
  "reason": "Inventário físico"
}
```

#### Histórico

```http
GET /api/v1/movements?productId=1&type=EXIT&from=2026-01-01T00:00:00&to=2026-12-31T23:59:59&page=0&size=20&sort=createdAt,desc
```

Cada movimentação retorna: `id`, `type`, `transferId`, dados do produto e depósito, `quantity`, `delta`, `balanceAfter`, `unitCost`, `totalCost`, fornecedor, motivo, `createdBy` e `createdAt`.

### Assistente

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/assistant/chat` | Responde uma pergunta em linguagem natural usando somente leitura dos dados. |

```json
{
  "question": "Quais produtos estão abaixo do estoque mínimo?"
}
```

```json
{
  "answer": "1 produto está abaixo do estoque mínimo: ...",
  "links": [{ "label": "Ver reposição pendente", "route": "/produtos?lowStock=1" }],
  "tool": "produtos_abaixo_minimo",
  "aiUsed": false
}
```

### Relatórios CSV

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/reports/stock.csv` | Exporta saldos de estoque. |
| `GET` | `/reports/movements.csv` | Exporta movimentações. |

Os dois endpoints aceitam os mesmos filtros das respectivas listagens. Resposta: `text/csv; charset=UTF-8`, com BOM UTF-8 e separador `;` para compatibilidade com Excel em português.

---

## Paginação, filtros e ordenação

Endpoints de listagem (`categories`, `suppliers`, `warehouses`, `products`, `stocks`, `movements`, `users`) aceitam:

| Parâmetro | Exemplo | Descrição |
|---|---|---|
| `page` | `0` | Página (base zero). |
| `size` | `20` | Itens por página (máximo 100). |
| `sort` | `name,asc` | Campo e direção. |

Filtros por endpoint:

- **Categorias / fornecedores / depósitos:** `q` (nome; fornecedores também por documento), `active`.
- **Produtos:** `q` (nome ou SKU), `categoryId`, `active`, `lowStock`.
- **Estoques:** `q` (nome ou SKU), `warehouseId`, `productId`, `lowStock`.
- **Movimentações:** `q` (nome ou SKU), `type`, `productId`, `warehouseId`, `from`, `to` (ISO 8601, ex.: `2026-11-30T00:00:00`).

Formato de página:

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

---

## Formato de erro

Erros usam `application/problem+json` (RFC 9457):

```json
{
  "type": "https://stockflow.local/errors/422",
  "title": "Regra de negócio violada",
  "status": 422,
  "detail": "Saldo insuficiente para saída. Disponível: 6 UN.",
  "instance": "/api/v1/movements/exit",
  "timestamp": "2026-11-30T18:20:00"
}
```

Erros de validação incluem o mapa `errors`:

```json
{
  "type": "https://stockflow.local/errors/400",
  "title": "Erro de validação",
  "status": 400,
  "detail": "Um ou mais campos são inválidos.",
  "instance": "/api/v1/products",
  "errors": {
    "sku": "SKU é obrigatório",
    "minStock": "Estoque mínimo não pode ser negativo"
  },
  "timestamp": "2026-11-30T18:20:00"
}
```

| Status | Uso |
|---|---|
| `400` | Validação, JSON inválido, parâmetro com tipo incorreto. |
| `401` | Token ausente/inválido ou credenciais incorretas. |
| `403` | Perfil sem permissão. |
| `404` | Recurso ou rota inexistente. |
| `405` | Método HTTP não suportado na rota. |
| `409` | Unicidade violada (SKU, CNPJ, código, nome, e-mail). |
| `415` | `Content-Type` não suportado. |
| `422` | Regra de negócio violada (saldo insuficiente, cadastro inativo, desativação bloqueada etc.). |
| `500` | Erro inesperado. |

---

## Exportação CSV

```http
GET /api/v1/reports/stock.csv
Authorization: Bearer <token>
```

- Codificação UTF-8 com BOM (`\uFEFF`).
- Separador `;`.
- Campos com `;`, aspas ou quebras de linha são escapados.
- Valores iniciados por `=`, `+`, `-` ou `@` recebem um apóstrofo para evitar injeção de fórmula em planilhas.
- `Content-Disposition` expõe o nome do arquivo (ex.: `estoque-2026-11-30.csv`).

---

## Testes

```powershell
.\mvnw.cmd test
```

Cobertura atual:

- **`StockTest`** — matemática do custo médio ponderado, saída e ajustes.
- **`AssistantServiceTest`** — roteamento determinístico, whitelist de ferramentas e rejeição de pergunta vazia.
- **`AssistantSecurityTest`** — autenticação obrigatória, acesso de ADMIN/VIEWER e validação da pergunta no endpoint do assistente.
- **`SpaWebIntegrationTest`** — rota raiz, deep links da SPA e proteção da API.
- **`StockFlowApiTest`** — testes de integração com MockMvc cobrindo:
  - exigência de autenticação e acesso com JWT;
  - entrada, saída e bloqueio de saldo negativo (`422`);
  - transferência com lançamentos vinculados;
  - ajuste de inventário e validações;
  - restrição de escrita para `VIEWER` (`403`);
  - SKU duplicado (`409`);
  - exportação CSV de estoque e movimentações;
  - bloqueio de desativação de depósito com saldo.

Os testes usam H2 em memória, Flyway e o perfil `test` (`src/test/resources/application-test.yml`).

---

## Docker

O `docker-compose.yml` sobe PostgreSQL 16 e a API no perfil `postgres`:

```bash
docker compose up --build
```

O `docker-compose.yml` exige as variáveis abaixo, sem valores padrão:

```powershell
$env:STOCKFLOW_DB_PASSWORD = "<senha-do-banco>"
$env:STOCKFLOW_JWT_SECRET = "<segredo-com-no-minimo-32-caracteres>"
$env:STOCKFLOW_ADMIN_EMAIL = "<seu-email>"
$env:STOCKFLOW_ADMIN_PASSWORD = "<sua-senha-forte>"
```

- API: <http://localhost:8080>
- PostgreSQL: `localhost:5432` (banco/usuário `stockflow`)
- Volume persistente: `stockflow-data`

Para subir apenas o banco e rodar a API localmente:

```bash
docker compose up -d db
```

---

## Estrutura do projeto

```text
stockflow/
├── .mvn/wrapper/                 Maven Wrapper
├── src/main/java/com/stockflow/
│   ├── ai/                       Assistente: cliente de IA, ferramentas e serviço
│   ├── api/                      Controllers REST
│   ├── config/                   Segurança, OpenAPI, auditoria, CORS, bootstrap
│   ├── domain/                   Entidades e enums
│   ├── dto/                      Requests/Responses
│   ├── exception/                Exceções e handler global
│   ├── repository/               Repositórios e Specifications
│   ├── security/                 JWT e handlers de autenticação
│   ├── service/                  Regras de negócio
│   └── util/                     Normalizer e CsvExporter
├── src/main/resources/
│   ├── application.yml
│   ├── application-postgres.yml
│   └── db/migration/V1__create_schema.sql
├── src/test/                     Testes unitários e de integração
├── Dockerfile
├── docker-compose.yml
├── requests.http
├── mvnw / mvnw.cmd
└── pom.xml
```

---

## Decisões de projeto

- **Saldo como entidade separada (`Stock`)** em vez de calcular a partir do histórico a cada consulta: leituras rápidas e `CHECK` de não negatividade no banco.
- **Histórico imutável**: movimentações nunca são editadas ou apagadas; correções são feitas por novo ajuste.
- **Lock pessimista no produto**: simplifica a consistência de saldo e custo médio entre múltiplos depósitos do mesmo produto.
- **Soft delete**: preserva o histórico e evita quebrar referências.
- **Transferência com dois lançamentos e `transferId`**: rastreabilidade completa e auditoria por depósito.
- **Custo médio por depósito**: cada saldo tem seu próprio custo médio, refletindo a realidade física de cada local.
- **JWT stateless**: simples de escalar horizontalmente; sem sessão no servidor.
- **ProblemDetail**: erros padronizados e legíveis por clientes.
- **H2 + PostgreSQL**: desenvolvimento rápido sem infraestrutura e produção em banco relacional robusto.
- **Flyway**: schema versionado e reproduzível em ambos os bancos.

---

## Limitações e próximos passos

- Não há endpoint de dashboard nem alerta dedicado de estoque baixo; o filtro `lowStock` atende consultas e exportações.
- Não há dados de demonstração/semeados além do administrador inicial.
- Não há exclusão física de cadastros nem edição/exclusão de movimentações (por design).
- Não há reserva de estoque, múltiplas unidades por produto, lotes/validade ou controle de séries.
- Não há refresh token nem revogação de JWT; o token expira pelo tempo configurado.
- Melhorias futuras sugeridas: refresh token, paginação por cursor no histórico, relatórios em PDF, integração com ERP, testes de carga e observabilidade com métricas de negócio.
