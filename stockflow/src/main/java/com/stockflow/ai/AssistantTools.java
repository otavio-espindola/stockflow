package com.stockflow.ai;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.stockflow.ai.dto.AssistantLink;
import com.stockflow.ai.dto.ToolResult;
import com.stockflow.domain.MovementType;
import com.stockflow.dto.category.CategoryResponse;
import com.stockflow.dto.movement.MovementResponse;
import com.stockflow.dto.product.ProductResponse;
import com.stockflow.dto.stock.StockResponse;
import com.stockflow.dto.supplier.SupplierResponse;
import com.stockflow.dto.warehouse.WarehouseResponse;
import com.stockflow.service.CategoryService;
import com.stockflow.service.MovementService;
import com.stockflow.service.ProductService;
import com.stockflow.service.StockService;
import com.stockflow.service.SupplierService;
import com.stockflow.service.WarehouseService;

@Service
public class AssistantTools {

    public static final String SEARCH_PRODUCTS = "buscar_produtos";
    public static final String WAREHOUSE_STOCK = "saldo_por_deposito";
    public static final String LOW_STOCK = "produtos_abaixo_minimo";
    public static final String MOVEMENT_HISTORY = "historico_movimentacoes";
    public static final String LIST_REGISTRIES = "listar_cadastros";
    public static final String HELP = "ajuda";

    private static final int LIMIT = 20;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final ProductService productService;
    private final StockService stockService;
    private final MovementService movementService;
    private final CategoryService categoryService;
    private final SupplierService supplierService;
    private final WarehouseService warehouseService;

    public AssistantTools(ProductService productService, StockService stockService,
            MovementService movementService, CategoryService categoryService,
            SupplierService supplierService, WarehouseService warehouseService) {
        this.productService = productService;
        this.stockService = stockService;
        this.movementService = movementService;
        this.categoryService = categoryService;
        this.supplierService = supplierService;
        this.warehouseService = warehouseService;
    }

    public Set<String> supported() {
        return Set.of(SEARCH_PRODUCTS, WAREHOUSE_STOCK, LOW_STOCK, MOVEMENT_HISTORY, LIST_REGISTRIES, HELP);
    }

    public ToolResult execute(String tool, Map<String, Object> arguments) {
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        if (tool == null || !supported().contains(tool)) {
            throw new IllegalArgumentException("Ferramenta não disponível para o assistente.");
        }

        return switch (tool) {
            case SEARCH_PRODUCTS -> searchProducts(args);
            case WAREHOUSE_STOCK -> warehouseStock(args);
            case LOW_STOCK -> lowStock();
            case MOVEMENT_HISTORY -> movementHistory(args);
            case LIST_REGISTRIES -> listRegistries(args);
            case HELP -> help(args);
            default -> throw new IllegalArgumentException("Ferramenta não disponível para o assistente.");
        };
    }

    private ToolResult searchProducts(Map<String, Object> args) {
        String q = text(args, "q", "termo", "nome", "produto", "sku");
        List<ProductResponse> items = productService
                .list(q.isBlank() ? null : q, null, null, null, PageRequest.of(0, LIMIT))
                .content();

        StringBuilder summary = new StringBuilder();
        if (items.isEmpty()) {
            summary.append("Nenhum produto encontrado")
                    .append(q.isBlank() ? "" : " para \"" + q + "\"")
                    .append(".");
        } else {
            summary.append("Encontrei ").append(items.size()).append(' ')
                    .append(items.size() == 1 ? "produto" : "produtos").append(".");
            for (ProductResponse item : items.subList(0, Math.min(10, items.size()))) {
                summary.append(' ').append(item.sku()).append(" — ").append(item.name())
                        .append(": ").append(number(item.totalStock())).append(' ').append(item.unit())
                        .append(" em estoque (mín. ").append(number(item.minStock())).append(").");
            }
        }

        String route = q.isBlank() ? "/produtos" : "/produtos?q=" + encode(q);
        return new ToolResult(summary.toString(), List.of(new AssistantLink("Ver produtos", route)));
    }

    private ToolResult warehouseStock(Map<String, Object> args) {
        String q = text(args, "sku", "q", "produto", "nome");
        Long productId = numberId(args, "productId", "produtoId");
        Long warehouseId = numberId(args, "warehouseId", "depositoId");

        if (productId == null && !q.isBlank()) {
            List<ProductResponse> found = productService
                    .list(q, null, null, null, PageRequest.of(0, 1)).content();
            if (!found.isEmpty()) {
                productId = found.get(0).id();
            }
        }
        if (warehouseId == null) {
            String code = text(args, "warehouse", "deposito", "code");
            if (!code.isBlank()) {
                List<WarehouseResponse> found = warehouseService.list(code, null, PageRequest.of(0, 1)).content();
                if (!found.isEmpty()) {
                    warehouseId = found.get(0).id();
                }
            }
        }

        List<StockResponse> items = stockService
                .list(q.isBlank() ? null : q, warehouseId, productId, null, PageRequest.of(0, LIMIT))
                .content();

        StringBuilder summary = new StringBuilder();
        if (items.isEmpty()) {
            summary.append("Nenhum saldo encontrado com esses filtros. "
                    + "Cadastre um depósito e registre uma entrada para criar saldo.");
        } else {
            summary.append(items.size() == 1 ? "Há 1 saldo" : "Há " + items.size() + " saldos")
                    .append(" registrados:");
            for (StockResponse item : items.subList(0, Math.min(10, items.size()))) {
                summary.append(' ').append(item.sku()).append(" no depósito ").append(item.warehouseCode())
                        .append(" (").append(item.warehouseName()).append("): ")
                        .append(number(item.quantity())).append(' ').append("un, custo médio ")
                        .append(money(item.averageCost())).append(", valor ")
                        .append(money(item.totalValue())).append(".");
            }
        }
        return new ToolResult(summary.toString(), List.of(new AssistantLink("Ver estoques", "/estoques")));
    }

    private ToolResult lowStock() {
        List<ProductResponse> items = productService
                .list(null, null, null, true, PageRequest.of(0, LIMIT)).content();

        StringBuilder summary = new StringBuilder();
        if (items.isEmpty()) {
            summary.append("Nenhum produto está abaixo do estoque mínimo no momento.");
        } else {
            summary.append(items.size() == 1
                    ? "1 produto está abaixo do estoque mínimo:"
                    : items.size() + " produtos estão abaixo do estoque mínimo:");
            for (ProductResponse item : items.subList(0, Math.min(10, items.size()))) {
                BigDecimal missing = item.minStock().subtract(item.totalStock());
                summary.append(' ').append(item.sku()).append(" — ").append(item.name())
                        .append(": saldo ").append(number(item.totalStock()))
                        .append(" / mín. ").append(number(item.minStock()))
                        .append(", faltam ").append(number(missing)).append(' ').append(item.unit()).append(".");
            }
        }
        return new ToolResult(summary.toString(),
                List.of(new AssistantLink("Ver reposição pendente", "/produtos?lowStock=1")));
    }

    private ToolResult movementHistory(Map<String, Object> args) {
        String q = text(args, "q", "produto", "sku", "nome");
        MovementType type = movementType(text(args, "type", "tipo", "movimento"));
        Long productId = numberId(args, "productId", "produtoId");
        Long warehouseId = numberId(args, "warehouseId", "depositoId");
        LocalDateTime from = date(args, false, "from", "de", "dataInicial");
        LocalDateTime to = date(args, true, "to", "ate", "dataFinal");

        List<MovementResponse> items = movementService
                .list(q.isBlank() ? null : q, type, productId, warehouseId, from, to, PageRequest.of(0, LIMIT))
                .content();

        StringBuilder summary = new StringBuilder();
        if (items.isEmpty()) {
            summary.append("Nenhuma movimentação encontrada com esses filtros.");
        } else {
            summary.append(items.size() == 1 ? "Há 1 lançamento:" : "Há " + items.size() + " lançamentos:");
            for (MovementResponse item : items.subList(0, Math.min(10, items.size()))) {
                summary.append(' ').append(item.createdAt().format(WHEN)).append(" — ")
                        .append(item.type().name()).append(" — ").append(item.sku())
                        .append(" em ").append(item.warehouseCode())
                        .append(" (").append(number(item.delta())).append(").");
            }
        }
        return new ToolResult(summary.toString(),
                List.of(new AssistantLink("Ver movimentações", "/movimentacoes")));
    }

    private ToolResult listRegistries(Map<String, Object> args) {
        String kind = fold(text(args, "kind", "tipo", "cadastro", "registro"));

        if (kind.contains("categoria")) {
            List<CategoryResponse> items = categoryService.list(null, null, PageRequest.of(0, LIMIT)).content();
            return new ToolResult(
                    "Há " + items.size() + (items.size() == 1 ? " categoria" : " categorias") + ": "
                            + names(items.stream().map(CategoryResponse::name).toList()) + ".",
                    List.of(new AssistantLink("Ver categorias", "/categorias")));
        }
        if (kind.contains("fornecedor")) {
            List<SupplierResponse> items = supplierService.list(null, null, PageRequest.of(0, LIMIT)).content();
            return new ToolResult(
                    "Há " + items.size() + (items.size() == 1 ? " fornecedor" : " fornecedores") + ": "
                            + names(items.stream().map(SupplierResponse::name).toList()) + ".",
                    List.of(new AssistantLink("Ver fornecedores", "/fornecedores")));
        }
        if (kind.contains("deposit")) {
            List<WarehouseResponse> items = warehouseService.list(null, null, PageRequest.of(0, LIMIT)).content();
            return new ToolResult(
                    "Há " + items.size() + (items.size() == 1 ? " depósito" : " depósitos") + ": "
                            + names(items.stream().map(item -> item.name() + " (" + item.code() + ")").toList())
                            + ".",
                    List.of(new AssistantLink("Ver depósitos", "/depositos")));
        }

        int categories = categoryService.list(null, null, PageRequest.of(0, LIMIT)).content().size();
        int suppliers = supplierService.list(null, null, PageRequest.of(0, LIMIT)).content().size();
        int warehouses = warehouseService.list(null, null, PageRequest.of(0, LIMIT)).content().size();
        String summary = "Cadastros: " + categories + " categoria(s), " + suppliers + " fornecedor(es) e "
                + warehouses + " depósito(s).";
        return new ToolResult(summary, List.of(
                new AssistantLink("Categorias", "/categorias"),
                new AssistantLink("Fornecedores", "/fornecedores"),
                new AssistantLink("Depósitos", "/depositos")));
    }

    private ToolResult help(Map<String, Object> args) {
        String topic = fold(text(args, "topico", "tema", "assunto", "duvida"));

        if (topic.contains("produto") || topic.contains("sku")) {
            return answer("Para cadastrar um produto, abra Produtos → Novo produto e informe SKU, nome, unidade, "
                    + "categoria ativa, estoque mínimo e custo unitário. O saldo só muda com movimentações.",
                    "/produtos", "Ver produtos");
        }
        if (topic.contains("entrada") || topic.contains("compra")) {
            return answer("Para registrar uma entrada, abra Movimentações → Entrada, selecione produto e depósito, "
                    + "informe quantidade, custo e, se quiser, o fornecedor. O custo médio é recalculado automaticamente.",
                    "/movimentacoes", "Ver movimentações");
        }
        if (topic.contains("saida") || topic.contains("venda") || topic.contains("perda")) {
            return answer("Para registrar uma saída, abra Movimentações → Saída, escolha produto e depósito, "
                    + "informe a quantidade e o motivo. A saída é bloqueada se o saldo ficar negativo.",
                    "/movimentacoes", "Ver movimentações");
        }
        if (topic.contains("transfer")) {
            return answer("Para transferir estoque, abra Movimentações → Transferir e informe produto, depósito de "
                    + "origem, depósito de destino e quantidade. O sistema gera dois lançamentos vinculados.",
                    "/movimentacoes", "Ver movimentações");
        }
        if (topic.contains("ajuste") || topic.contains("inventario")) {
            return answer("Para ajustar o inventário, abra Movimentações → Ajustar, selecione produto e depósito e "
                    + "informe o novo saldo absoluto e o motivo. A diferença fica registrada no histórico.",
                    "/movimentacoes", "Ver movimentações");
        }
        if (topic.contains("estoque") || topic.contains("saldo") || topic.contains("baixo")) {
            return answer("A tela Estoques mostra o saldo por produto e depósito com custo médio e valor total. "
                    + "Em Produtos, o filtro Estoque baixo lista itens no mínimo ou abaixo dele.",
                    "/estoques", "Ver estoques");
        }
        if (topic.contains("csv") || topic.contains("relatorio") || topic.contains("export")) {
            return answer("Use Exportar CSV em Estoques ou Movimentações. Os filtros ativos são preservados e o "
                    + "arquivo vem em UTF-8 com separador ponto e vírgula, pronto para Excel em português.",
                    "/estoques", "Ver estoques");
        }
        if (topic.contains("perfil") || topic.contains("permiss") || topic.contains("usuario")) {
            return answer("ADMIN acessa tudo, inclusive usuários e ativação de cadastros. OPERATOR cadastra e "
                    + "movimenta estoque. VIEWER apenas consulta e exporta. Usuários são criados em Usuários.",
                    "/usuarios", "Ver usuários");
        }
        return answer("Posso explicar cadastros, movimentações, saldos, estoque baixo, CSV e perfis, além de "
                + "consultar dados reais do StockFlow. Pergunte, por exemplo, quais produtos estão abaixo do mínimo.",
                "/painel", "Ver painel");
    }

    private ToolResult answer(String text, String route, String label) {
        return new ToolResult(text, List.of(new AssistantLink(label, route)));
    }

    private static String names(List<String> values) {
        if (values.isEmpty()) {
            return "nenhum";
        }
        List<String> shown = new ArrayList<>(values.subList(0, Math.min(5, values.size())));
        if (values.size() > shown.size()) {
            shown.add("e outros " + (values.size() - shown.size()));
        }
        return String.join(", ", shown);
    }

    private static MovementType movementType(String value) {
        String type = fold(value);
        if (type.contains("transfer")) {
            return MovementType.TRANSFER_OUT;
        }
        if (type.contains("entrada") || type.contains("compra")) {
            return MovementType.ENTRY;
        }
        if (type.contains("saida") || type.contains("venda") || type.contains("perda")) {
            return MovementType.EXIT;
        }
        if (type.contains("ajuste") || type.contains("inventario")) {
            return MovementType.ADJUSTMENT;
        }
        return null;
    }

    private static LocalDateTime date(Map<String, Object> args, boolean endOfDay, String... keys) {
        String value = text(args, keys);
        if (value.isBlank()) {
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(value.substring(0, Math.min(10, value.length())));
            return endOfDay ? date.atTime(LocalTime.MAX) : date.atStartOfDay();
        } catch (Exception exception) {
            return null;
        }
    }

    private static Long numberId(Map<String, Object> args, String... keys) {
        String value = text(args, keys);
        if (value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static String text(Map<String, Object> args, String... keys) {
        for (String key : keys) {
            Object value = args.get(key);
            if (value == null) {
                continue;
            }
            String cleaned = String.valueOf(value)
                    .replaceAll("[\\p{Cntrl}&&[^\\r\\n\\t]]", " ")
                    .trim();
            if (!cleaned.isBlank()) {
                return cleaned.length() > 120 ? cleaned.substring(0, 120) : cleaned;
            }
        }
        return "";
    }

    private static String fold(String value) {
        return java.text.Normalizer.normalize(value.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFKD)
                .replaceAll("\\p{M}", "");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String number(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }

    private static String money(BigDecimal value) {
        return "R$ " + String.format(Locale.ROOT, "%.2f", value == null ? BigDecimal.ZERO : value)
                .replace('.', ',');
    }
}
