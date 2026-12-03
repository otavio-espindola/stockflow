const fs = require("fs");
const path = require("path");

const BASE = "{{baseUrl}}";
const jsonHeader = [{ key: "Content-Type", value: "application/json" }];

function url(p) {
  return {
    raw: `${BASE}${p}`,
    host: [BASE],
    path: p.split("/").filter(Boolean),
  };
}

function request(name, method, p, options = {}) {
  const item = {
    name,
    request: {
      method,
      header: options.body ? jsonHeader : [],
      url: url(p),
    },
    response: [],
  };

  if (options.body) {
    item.request.body = {
      mode: "raw",
      raw: JSON.stringify(options.body, null, 2),
      options: { raw: { language: "json" } },
    };
  }

  if (options.auth === "none") {
    item.request.auth = { type: "noauth" };
  } else if (options.bearer) {
    item.request.auth = {
      type: "bearer",
      bearer: [{ key: "token", value: options.bearer, type: "string" }],
    };
  }

  if (options.description) {
    item.request.description = options.description;
  }

  if (options.test) {
    item.event = [
      {
        listen: "test",
        script: {
          type: "text/javascript",
          // Cada script roda em um escopo isolado para evitar redeclaração de `const`.
          exec: ["(function () {", ...options.test, "})();"],
        },
      },
    ];
  }

  return item;
}

function folder(name, description, items) {
  return { name, description, item: items };
}

const collection = {
  info: {
    _postman_id: "5b3f0f6e-4f7f-4f1f-9f2f-2f8f0f6e4f7f",
    name: "StockFlow API",
    description:
      "Coleção completa da API StockFlow. Execute as pastas na ordem para criar os dados e testar o fluxo de estoque. O login salva o token automaticamente nas variáveis da coleção.",
    schema: "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
  },
  auth: {
    type: "bearer",
    bearer: [{ key: "token", value: "{{token}}", type: "string" }],
  },
  variable: [
    { key: "baseUrl", value: "http://localhost:8080", type: "string" },
    { key: "adminEmail", value: "admin@stockflow.local", type: "string" },
    { key: "adminPassword", value: "admin123", type: "string" },
    { key: "token", value: "", type: "string" },
    { key: "userId", value: "", type: "string" },
    { key: "viewerEmail", value: "viewer@stockflow.local", type: "string" },
    { key: "viewerPassword", value: "viewer123", type: "string" },
    { key: "viewerToken", value: "", type: "string" },
    { key: "viewerUserId", value: "", type: "string" },
    { key: "categoryId", value: "", type: "string" },
    { key: "supplierId", value: "", type: "string" },
    { key: "sourceWarehouseId", value: "", type: "string" },
    { key: "destinationWarehouseId", value: "", type: "string" },
    { key: "productId", value: "", type: "string" },
  ],
  item: [
    folder("Autenticação", "Login e dados do usuário autenticado.", [
      request("Login ADMIN", "POST", "/api/v1/auth/login", {
        auth: "none",
        body: {
          email: "{{adminEmail}}",
          password: "{{adminPassword}}",
        },
        description:
          "Autentica e salva `token` e `userId` nas variáveis da coleção. Credenciais padrão: admin@stockflow.local / admin123.",
        test: [
          "const data = pm.response.json();",
          'pm.test("Status 200", () => pm.response.to.have.status(200));',
          'pm.collectionVariables.set("token", data.accessToken);',
          'pm.collectionVariables.set("userId", data.user.id);',
          'pm.test("Token recebido", () => pm.expect(data.accessToken).to.be.a("string").and.not.empty);',
        ],
      }),
      request("Usuário autenticado (me)", "GET", "/api/v1/auth/me", {
        test: ['pm.test("Status 200", () => pm.response.to.have.status(200));'],
      }),
    ]),

    folder("Usuários (ADMIN)", "Somente ADMIN gerencia usuários.", [
      request("Criar usuário VIEWER", "POST", "/api/v1/users", {
        body: {
          name: "Consulta",
          email: "{{viewerEmail}}",
          password: "{{viewerPassword}}",
          role: "VIEWER",
        },
        description:
          "Cria um usuário somente leitura e salva `viewerUserId`. Se o e-mail já existir, retorna 409.",
        test: [
          "const data = pm.response.json();",
          'pm.collectionVariables.set("viewerUserId", data.id);',
          'pm.test("Status 201", () => pm.response.to.have.status(201));',
        ],
      }),
      request("Login VIEWER", "POST", "/api/v1/auth/login", {
        auth: "none",
        body: {
          email: "{{viewerEmail}}",
          password: "{{viewerPassword}}",
        },
        description: "Salva `viewerToken` para os testes de permissão.",
        test: [
          "const data = pm.response.json();",
          'pm.collectionVariables.set("viewerToken", data.accessToken);',
          'pm.test("Status 200", () => pm.response.to.have.status(200));',
        ],
      }),
      request("Listar usuários", "GET", "/api/v1/users?page=0&size=20&sort=name,asc", {}),
      request("Buscar usuário por ID", "GET", "/api/v1/users/{{userId}}", {}),
    ]),

    folder("Categorias", "CRUD e ativação/desativação de categorias.", [
      request("Criar categoria", "POST", "/api/v1/categories", {
        body: { name: "Bebidas", description: "Bebidas em geral" },
        description: "Salva `categoryId`.",
        test: [
          "const data = pm.response.json();",
          'pm.collectionVariables.set("categoryId", data.id);',
          'pm.test("Status 201", () => pm.response.to.have.status(201));',
        ],
      }),
      request(
        "Listar categorias",
        "GET",
        "/api/v1/categories?q=beb&active=true&page=0&size=20&sort=name,asc",
        {},
      ),
      request("Buscar categoria por ID", "GET", "/api/v1/categories/{{categoryId}}", {}),
      request("Atualizar categoria", "PUT", "/api/v1/categories/{{categoryId}}", {
        body: { name: "Bebidas e Sucos", description: "Bebidas, sucos e refrigerantes" },
        test: ['pm.test("Status 200", () => pm.response.to.have.status(200));'],
      }),
      request("Desativar categoria", "DELETE", "/api/v1/categories/{{categoryId}}", {
        description:
          "Retorna 204 quando não há produtos ativos. Se houver, retorna 422 (regra de negócio).",
        test: ['pm.test("Status 204", () => pm.response.to.have.status(204));'],
      }),
      request("Reativar categoria", "PATCH", "/api/v1/categories/{{categoryId}}/activate", {}),
    ]),

    folder("Fornecedores", "CRUD e ativação/desativação de fornecedores.", [
      request("Criar fornecedor", "POST", "/api/v1/suppliers", {
        body: {
          name: "Distribuidora ABC",
          document: "12.345.678/0001-90",
          email: "contato@abc.com",
          phone: "(11) 99999-0000",
          address: "Av. Brasil, 1000",
        },
        description: "Salva `supplierId`. O CNPJ é normalizado para apenas dígitos.",
        test: [
          "const data = pm.response.json();",
          'pm.collectionVariables.set("supplierId", data.id);',
          'pm.test("Status 201", () => pm.response.to.have.status(201));',
        ],
      }),
      request(
        "Listar fornecedores",
        "GET",
        "/api/v1/suppliers?q=abc&active=true&page=0&size=20&sort=name,asc",
        {},
      ),
      request("Buscar fornecedor por ID", "GET", "/api/v1/suppliers/{{supplierId}}", {}),
      request("Atualizar fornecedor", "PUT", "/api/v1/suppliers/{{supplierId}}", {
        body: {
          name: "Distribuidora ABC Ltda",
          document: "12.345.678/0001-90",
          email: "vendas@abc.com",
          phone: "(11) 98888-0000",
          address: "Av. Brasil, 1000",
        },
      }),
      request("Desativar fornecedor", "DELETE", "/api/v1/suppliers/{{supplierId}}", {}),
      request("Reativar fornecedor", "PATCH", "/api/v1/suppliers/{{supplierId}}/activate", {}),
    ]),

    folder("Depósitos", "CRUD e ativação/desativação de depósitos.", [
      request("Criar depósito de origem", "POST", "/api/v1/warehouses", {
        body: { name: "Depósito Central", code: "CENTRAL", address: "Rua A, 100" },
        description: "Salva `sourceWarehouseId`.",
        test: [
          "const data = pm.response.json();",
          'pm.collectionVariables.set("sourceWarehouseId", data.id);',
          'pm.test("Status 201", () => pm.response.to.have.status(201));',
        ],
      }),
      request("Criar depósito de destino", "POST", "/api/v1/warehouses", {
        body: { name: "Depósito Loja", code: "LOJA" },
        description: "Salva `destinationWarehouseId`.",
        test: [
          "const data = pm.response.json();",
          'pm.collectionVariables.set("destinationWarehouseId", data.id);',
          'pm.test("Status 201", () => pm.response.to.have.status(201));',
        ],
      }),
      request(
        "Listar depósitos",
        "GET",
        "/api/v1/warehouses?q=dep&active=true&page=0&size=20&sort=name,asc",
        {},
      ),
      request("Buscar depósito de origem", "GET", "/api/v1/warehouses/{{sourceWarehouseId}}", {}),
      request("Atualizar depósito de origem", "PUT", "/api/v1/warehouses/{{sourceWarehouseId}}", {
        body: { name: "Depósito Central", code: "CENTRAL", address: "Rua A, 200" },
      }),
      request("Desativar depósito de origem", "DELETE", "/api/v1/warehouses/{{sourceWarehouseId}}", {
        description: "Executar antes de criar saldo. Com saldo, retorna 422.",
      }),
      request("Reativar depósito de origem", "PATCH", "/api/v1/warehouses/{{sourceWarehouseId}}/activate", {}),
    ]),

    folder("Produtos", "CRUD, filtros e ativação/desativação de produtos.", [
      request("Criar produto", "POST", "/api/v1/products", {
        body: {
          sku: "COCA-2L",
          name: "Coca-Cola 2L",
          description: "Refrigerante de cola 2 litros",
          unit: "UN",
          categoryId: "{{categoryId}}",
          minStock: 5,
          lastUnitCost: 0,
        },
        description:
          "Salva `productId`. `categoryId` é interpolado da variável, portanto o JSON é montado como texto.",
        test: [
          "const data = pm.response.json();",
          'pm.collectionVariables.set("productId", data.id);',
          'pm.test("Status 201", () => pm.response.to.have.status(201));',
        ],
      }),
      request(
        "Listar produtos",
        "GET",
        "/api/v1/products?active=true&page=0&size=20&sort=name,asc",
        {},
      ),
      request("Listar produtos com estoque baixo", "GET", "/api/v1/products?lowStock=true", {}),
      request("Buscar produto por ID", "GET", "/api/v1/products/{{productId}}", {}),
      request("Atualizar produto", "PUT", "/api/v1/products/{{productId}}", {
        body: {
          sku: "COCA-2L",
          name: "Coca-Cola 2L",
          description: "Refrigerante de cola 2 litros",
          unit: "UN",
          categoryId: "{{categoryId}}",
          minStock: 5,
          lastUnitCost: 5.5,
        },
        description: "Alterar a unidade com saldo em estoque retorna 422.",
      }),
      request("Desativar produto", "DELETE", "/api/v1/products/{{productId}}", {
        description: "Executar antes de criar saldo. Com saldo, retorna 422.",
      }),
      request("Reativar produto", "PATCH", "/api/v1/products/{{productId}}/activate", {}),
    ]),

    folder("Movimentações", "Entrada, saída, transferência, ajuste e histórico.", [
      request("Entrada de estoque", "POST", "/api/v1/movements/entry", {
        body: {
          productId: "{{productId}}",
          warehouseId: "{{sourceWarehouseId}}",
          quantity: 10,
          unitCost: 5.5,
          supplierId: "{{supplierId}}",
          note: "Compra inicial",
        },
        description: "Recalcula o custo médio ponderado e registra ENTRY.",
        test: [
          'pm.test("Status 201", () => pm.response.to.have.status(201));',
          'pm.test("Saldo 10", () => pm.expect(pm.response.json().balanceAfter).to.eql(10));',
        ],
      }),
      request("Saída de estoque", "POST", "/api/v1/movements/exit", {
        body: {
          productId: "{{productId}}",
          warehouseId: "{{sourceWarehouseId}}",
          quantity: 4,
          reason: "Venda",
        },
        description: "Quantidade maior que o saldo retorna 422.",
        test: [
          'pm.test("Status 201", () => pm.response.to.have.status(201));',
          'pm.test("Saldo 6", () => pm.expect(pm.response.json().balanceAfter).to.eql(6));',
        ],
      }),
      request("Transferência entre depósitos", "POST", "/api/v1/movements/transfer", {
        body: {
          productId: "{{productId}}",
          sourceWarehouseId: "{{sourceWarehouseId}}",
          destinationWarehouseId: "{{destinationWarehouseId}}",
          quantity: 2,
          note: "Reposição da loja",
        },
        description: "Gera TRANSFER_OUT e TRANSFER_IN com o mesmo transferId.",
        test: [
          'pm.test("Status 201", () => pm.response.to.have.status(201));',
          "const data = pm.response.json();",
          'pm.test("Lançamentos vinculados", () => pm.expect(data.source.transferId).to.eql(data.destination.transferId));',
        ],
      }),
      request("Ajuste de inventário", "POST", "/api/v1/movements/adjustment", {
        body: {
          productId: "{{productId}}",
          warehouseId: "{{sourceWarehouseId}}",
          newQuantity: 3,
          reason: "Inventário físico",
        },
        description: "Define o saldo final e registra a diferença em delta.",
      }),
      request(
        "Listar histórico",
        "GET",
        "/api/v1/movements?page=0&size=20&sort=createdAt,desc",
        {},
      ),
      request(
        "Listar histórico por período e tipo",
        "GET",
        "/api/v1/movements?type=EXIT&from=2026-01-01T00:00:00&to=2026-12-31T23:59:59&page=0&size=20",
        {},
      ),
    ]),

    folder("Estoques", "Consultas de saldo por produto e depósito.", [
      request(
        "Listar estoques",
        "GET",
        "/api/v1/stocks?page=0&size=20&sort=product.name,asc",
        {},
      ),
      request(
        "Listar estoques com estoque baixo",
        "GET",
        "/api/v1/stocks?lowStock=true&page=0&size=20",
        {},
      ),
      request(
        "Consultar saldo no depósito de origem",
        "GET",
        "/api/v1/stocks/{{productId}}/{{sourceWarehouseId}}",
        {},
      ),
      request(
        "Consultar saldo no depósito de destino",
        "GET",
        "/api/v1/stocks/{{productId}}/{{destinationWarehouseId}}",
        {},
      ),
    ]),

    folder("Relatórios CSV", "Exportações em CSV (UTF-8 com BOM, separador ;).", [
      request("Exportar estoque CSV", "GET", "/api/v1/reports/stock.csv", {}),
      request("Exportar movimentações CSV", "GET", "/api/v1/reports/movements.csv", {}),
    ]),

    folder("Segurança", "Testes de autenticação e autorização.", [
      request("VIEWER tenta criar categoria (403)", "POST", "/api/v1/categories", {
        auth: "none",
        body: { name: "Proibida" },
        description: "Usa o token do VIEWER no header e espera 403.",
        test: ['pm.test("Status 403", () => pm.response.to.have.status(403));'],
      }),
      request("Acesso sem token (401)", "GET", "/api/v1/products", {
        auth: "none",
        description: "Sem header Authorization, espera 401.",
        test: ['pm.test("Status 401", () => pm.response.to.have.status(401));'],
      }),
    ]),
  ],
};

// Ajustes necessários para corpos que contêm variáveis {{...}}:
// JSON.stringify os transforma em strings; abaixo reidratamos os IDs numéricos.
const productsFolder = collection.item.find((f) => f.name === "Produtos");
for (const item of productsFolder.item) {
  if (item.request.body) {
    item.request.body.raw = item.request.body.raw
      .replace(/"categoryId": "\{\{categoryId\}\}"/g, '"categoryId": {{categoryId}}')
      .replace(/"lastUnitCost": "5.5"/g, '"lastUnitCost": 5.5');
  }
}

const movementsFolder = collection.item.find((f) => f.name === "Movimentações");
for (const item of movementsFolder.item) {
  if (item.request.body) {
    item.request.body.raw = item.request.body.raw
      .replace(/"productId": "\{\{productId\}\}"/g, '"productId": {{productId}}')
      .replace(/"warehouseId": "\{\{sourceWarehouseId\}\}"/g, '"warehouseId": {{sourceWarehouseId}}')
      .replace(/"sourceWarehouseId": "\{\{sourceWarehouseId\}\}"/g, '"sourceWarehouseId": {{sourceWarehouseId}}')
      .replace(
        /"destinationWarehouseId": "\{\{destinationWarehouseId\}\}"/g,
        '"destinationWarehouseId": {{destinationWarehouseId}}',
      )
      .replace(/"supplierId": "\{\{supplierId\}\}"/g, '"supplierId": {{supplierId}}');
  }
}

// VIEWER 403 precisa enviar o token do viewer explicitamente.
const securityFolder = collection.item.find((f) => f.name === "Segurança");
const forbidden = securityFolder.item.find((i) => i.name.includes("403"));
forbidden.request.header = [
  { key: "Content-Type", value: "application/json" },
  { key: "Authorization", value: "Bearer {{viewerToken}}" },
];

const outputDir = path.join(__dirname);
const outputFile = path.join(outputDir, "StockFlow.postman_collection.json");
fs.writeFileSync(outputFile, JSON.stringify(collection, null, 2), "utf8");
console.log(`Gerado: ${outputFile}`);
