package com.stockflow;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StockFlowApiTest {

    private static final String ADMIN_EMAIL = "admin@stockflow.test";
    private static final String ADMIN_PASSWORD = "SenhaDeTeste@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveExigirAutenticacaoEPermitirAcessoComToken() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized());

        String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);

        mockMvc.perform(get("/api/v1/products").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void deveRegistrarEntradaSaidaEBloquearSaldoNegativo() throws Exception {
        String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        long categoryId = createCategory(token, "Bebidas");
        long warehouseId = createWarehouse(token, "Depósito Central", "CENTRAL");
        long productId = createProduct(token, "COCA-2L", categoryId);

        postJson("/api/v1/movements/entry", token, entryBody(productId, warehouseId, "10", "5.50"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("ENTRY"))
                .andExpect(jsonPath("$.balanceAfter").value(10.0))
                .andExpect(jsonPath("$.unitCost").value(5.5));

        mockMvc.perform(get("/api/v1/stocks/{productId}/{warehouseId}", productId, warehouseId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10.0))
                .andExpect(jsonPath("$.averageCost").value(5.5))
                .andExpect(jsonPath("$.totalValue").value(55.0));

        postJson("/api/v1/movements/exit", token, exitBody(productId, warehouseId, "4", "Venda"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("EXIT"))
                .andExpect(jsonPath("$.balanceAfter").value(6.0));

        postJson("/api/v1/movements/exit", token, exitBody(productId, warehouseId, "100", "Venda"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"))
                .andExpect(jsonPath("$.detail", containsString("Saldo insuficiente")));

        mockMvc.perform(get("/api/v1/stocks/{productId}/{warehouseId}", productId, warehouseId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(6.0));

        mockMvc.perform(get("/api/v1/movements").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void deveTransferirEntreDepositosELinkarMovimentos() throws Exception {
        String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        long categoryId = createCategory(token, "Alimentos");
        long sourceId = createWarehouse(token, "Depósito A", "DEP-A");
        long destinationId = createWarehouse(token, "Depósito B", "DEP-B");
        long productId = createProduct(token, "ARROZ-5KG", categoryId);

        postJson("/api/v1/movements/entry", token, entryBody(productId, sourceId, "10", "20.00"))
                .andExpect(status().isCreated());

        Map<String, Object> transfer = new LinkedHashMap<>();
        transfer.put("productId", productId);
        transfer.put("sourceWarehouseId", sourceId);
        transfer.put("destinationWarehouseId", destinationId);
        transfer.put("quantity", new BigDecimal("3"));
        transfer.put("note", "Reposição");

        postJson("/api/v1/movements/transfer", token, transfer)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transferId").isNotEmpty())
                .andExpect(jsonPath("$.source.type").value("TRANSFER_OUT"))
                .andExpect(jsonPath("$.source.balanceAfter").value(7.0))
                .andExpect(jsonPath("$.destination.type").value("TRANSFER_IN"))
                .andExpect(jsonPath("$.destination.balanceAfter").value(3.0));

        mockMvc.perform(get("/api/v1/stocks/{productId}/{warehouseId}", productId, sourceId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(7.0));

        mockMvc.perform(get("/api/v1/stocks/{productId}/{warehouseId}", productId, destinationId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(3.0))
                .andExpect(jsonPath("$.averageCost").value(20.0));
    }

    @Test
    void deveAjustarEstoqueEValidarRegras() throws Exception {
        String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        long categoryId = createCategory(token, "Limpeza");
        long warehouseId = createWarehouse(token, "Depósito Limpeza", "LIMP");
        long productId = createProduct(token, "DETERGENTE", categoryId);

        postJson("/api/v1/movements/entry", token, entryBody(productId, warehouseId, "10", "2.00"))
                .andExpect(status().isCreated());

        Map<String, Object> adjustment = new LinkedHashMap<>();
        adjustment.put("productId", productId);
        adjustment.put("warehouseId", warehouseId);
        adjustment.put("newQuantity", new BigDecimal("4"));
        adjustment.put("reason", "Inventário físico");

        postJson("/api/v1/movements/adjustment", token, adjustment)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.delta").value(-6.0))
                .andExpect(jsonPath("$.balanceAfter").value(4.0));

        adjustment.put("newQuantity", new BigDecimal("-1"));
        postJson("/api/v1/movements/adjustment", token, adjustment)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newQuantity").exists());

        adjustment.put("newQuantity", new BigDecimal("4"));
        postJson("/api/v1/movements/adjustment", token, adjustment)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("já é o saldo atual")));
    }

    @Test
    void deveRestringirOperacoesDeEscritaParaViewer() throws Exception {
        String adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);

        Map<String, Object> user = new LinkedHashMap<>();
        user.put("name", "Consultor");
        user.put("email", "viewer@stockflow.test");
        user.put("password", "SenhaViewer@123");
        user.put("role", "VIEWER");
        postJson("/api/v1/users", adminToken, user).andExpect(status().isCreated());

        String viewerToken = login("viewer@stockflow.test", "SenhaViewer@123");

        mockMvc.perform(get("/api/v1/products").header(HttpHeaders.AUTHORIZATION, bearer(viewerToken)))
                .andExpect(status().isOk());

        postJson("/api/v1/categories", viewerToken, Map.of("name", "Proibida"))
                .andExpect(status().isForbidden());

        postJson("/api/v1/movements/entry", viewerToken, entryBody(1L, 1L, "1", "1.00"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveImpedirSkuDuplicado() throws Exception {
        String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        long categoryId = createCategory(token, "Eletrônicos");

        createProduct(token, "TV-55", categoryId);

        Map<String, Object> duplicate = productBody("tv-55", categoryId);
        postJson("/api/v1/products", token, duplicate)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("SKU")));
    }

    @Test
    void deveExportarCsvDeEstoqueEMovimentacoes() throws Exception {
        String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        long categoryId = createCategory(token, "Papelaria");
        long warehouseId = createWarehouse(token, "Depósito Papelaria", "PAP");
        long productId = createProduct(token, "CANETA-AZUL", categoryId);

        postJson("/api/v1/movements/entry", token, entryBody(productId, warehouseId, "25", "1.50"))
                .andExpect(status().isCreated());

        MvcResult stockCsv = mockMvc.perform(get("/api/v1/reports/stock.csv")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn();

        String stockContent = stockCsv.getResponse().getContentAsString(StandardCharsets.UTF_8);
        org.assertj.core.api.Assertions.assertThat(stockContent)
                .contains("SKU;Produto")
                .contains("CANETA-AZUL")
                .contains("PAP");

        MvcResult movementCsv = mockMvc.perform(get("/api/v1/reports/movements.csv")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andReturn();

        String movementContent = movementCsv.getResponse().getContentAsString(StandardCharsets.UTF_8);
        org.assertj.core.api.Assertions.assertThat(movementContent)
                .contains("ENTRY")
                .contains("CANETA-AZUL");
    }

    @Test
    void deveImpedirDesativacaoDeDepositoComSaldo() throws Exception {
        String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);
        long categoryId = createCategory(token, "Ferramentas");
        long warehouseId = createWarehouse(token, "Depósito Ferramentas", "FERR");
        long productId = createProduct(token, "MARTELO", categoryId);

        postJson("/api/v1/movements/entry", token, entryBody(productId, warehouseId, "2", "30.00"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/warehouses/{id}", warehouseId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("saldo")));
    }

    private org.springframework.test.web.servlet.ResultActions postJson(String path, String token,
            Map<String, Object> body) throws Exception {
        return mockMvc.perform(post(path)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).path("accessToken").asText();
    }

    private long createCategory(String token, String name) throws Exception {
        MvcResult result = postJson("/api/v1/categories", token, Map.of("name", name))
                .andExpect(status().isCreated())
                .andReturn();
        return id(result);
    }

    private long createWarehouse(String token, String name, String code) throws Exception {
        MvcResult result = postJson("/api/v1/warehouses", token, Map.of("name", name, "code", code))
                .andExpect(status().isCreated())
                .andReturn();
        return id(result);
    }

    private long createProduct(String token, String sku, long categoryId) throws Exception {
        MvcResult result = postJson("/api/v1/products", token, productBody(sku, categoryId))
                .andExpect(status().isCreated())
                .andReturn();
        return id(result);
    }

    private Map<String, Object> productBody(String sku, long categoryId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sku", sku);
        body.put("name", "Produto " + sku);
        body.put("description", "Produto de teste");
        body.put("unit", "UN");
        body.put("categoryId", categoryId);
        body.put("minStock", new BigDecimal("5"));
        body.put("lastUnitCost", new BigDecimal("0"));
        return body;
    }

    private Map<String, Object> entryBody(long productId, long warehouseId, String quantity, String unitCost) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", productId);
        body.put("warehouseId", warehouseId);
        body.put("quantity", new BigDecimal(quantity));
        body.put("unitCost", new BigDecimal(unitCost));
        body.put("note", "Compra de teste");
        return body;
    }

    private Map<String, Object> exitBody(long productId, long warehouseId, String quantity, String reason) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", productId);
        body.put("warehouseId", warehouseId);
        body.put("quantity", new BigDecimal(quantity));
        body.put("reason", reason);
        return body;
    }

    private long id(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("id").asLong();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
