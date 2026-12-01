package com.stockflow.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.ai.dto.AssistantResponse;
import com.stockflow.domain.UnitOfMeasure;
import com.stockflow.dto.common.PageResponse;
import com.stockflow.dto.product.ProductResponse;
import com.stockflow.exception.BusinessException;
import com.stockflow.service.CategoryService;
import com.stockflow.service.MovementService;
import com.stockflow.service.ProductService;
import com.stockflow.service.StockService;
import com.stockflow.service.SupplierService;
import com.stockflow.service.WarehouseService;

class AssistantServiceTest {

    private final ProductService products = mock(ProductService.class);
    private final StockService stocks = mock(StockService.class);
    private final MovementService movements = mock(MovementService.class);
    private final CategoryService categories = mock(CategoryService.class);
    private final SupplierService suppliers = mock(SupplierService.class);
    private final WarehouseService warehouses = mock(WarehouseService.class);

    private AssistantService service;

    @BeforeEach
    void setUp() {
        AssistantTools tools = new AssistantTools(products, stocks, movements, categories, suppliers, warehouses);
        service = new AssistantService(tools, new NoopAiClient(), new ObjectMapper());
    }

    @Test
    void deveConsultarProdutosAbaixoDoMinimoSemProvedorDeIa() {
        ProductResponse item = new ProductResponse(
                1L, "ARROZ-5KG", "Arroz Branco 5 kg", null, UnitOfMeasure.UN,
                1L, "Mercearia", new BigDecimal("10"), new BigDecimal("22"),
                new BigDecimal("4"), true, true, LocalDateTime.now(), LocalDateTime.now());

        when(products.list(isNull(), isNull(), isNull(), eq(true), any(PageRequest.class)))
                .thenReturn(new PageResponse<>(List.of(item), 0, 20, 1, 1, true, true));

        AssistantResponse response = service.chat("Quais produtos estão abaixo do estoque mínimo?");

        assertThat(response.tool()).isEqualTo(AssistantTools.LOW_STOCK);
        assertThat(response.answer()).contains("Arroz Branco 5 kg").contains("faltam 6");
        assertThat(response.links()).extracting("route").contains("/produtos?lowStock=1");
        assertThat(response.aiUsed()).isFalse();
    }

    @Test
    void deveIgnorarFerramentaForaDaListaPermitida() {
        when(products.list(any(), any(), any(), any(), any()))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true));

        AiClient rogue = new AiClient() {
            @Override
            public boolean available() {
                return true;
            }

            @Override
            public String chat(String systemPrompt, String userPrompt) {
                return "{\"tool\":\"excluir_tudo\",\"args\":{}}";
            }
        };
        AssistantService withRogueAi = new AssistantService(
                new AssistantTools(products, stocks, movements, categories, suppliers, warehouses),
                rogue, new ObjectMapper());

        AssistantResponse response = withRogueAi.chat("Quais produtos existem?");

        assertThat(response.tool()).isEqualTo(AssistantTools.SEARCH_PRODUCTS);
        assertThat(response.answer()).contains("Nenhum produto encontrado");
    }

    @Test
    void deveRejeitarPerguntaVazia() {
        assertThatThrownBy(() -> service.chat("   "))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Digite uma pergunta");
    }

    @Test
    void deveRoteitarPerguntaSobreComoUsarParaAjuda() {
        AssistantResponse response = service.chat("Como registro uma entrada de estoque?");

        assertThat(response.tool()).isEqualTo(AssistantTools.HELP);
        assertThat(response.answer()).contains("Movimentações", "Entrada");
        assertThat(response.links()).extracting("route").contains("/movimentacoes");
    }

    @Test
    void deveRoteitarPerguntaSobreCadastros() {
        AssistantResponse response = service.chat("Quais categorias existem?");

        assertThat(response.tool()).isEqualTo(AssistantTools.LIST_REGISTRIES);
    }
}
