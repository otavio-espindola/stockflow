package com.stockflow;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.stockflow.domain.Product;
import com.stockflow.domain.Stock;
import com.stockflow.domain.Warehouse;

class StockTest {

    private final Stock stock = new Stock(
            org.mockito.Mockito.mock(Product.class),
            org.mockito.Mockito.mock(Warehouse.class));

    @Test
    void calculaCustoMedioPonderadoNasEntradas() {
        stock.applyEntry(new BigDecimal("10"), new BigDecimal("5.0000"));
        assertThat(stock.getQuantity()).isEqualByComparingTo("10");
        assertThat(stock.getAverageCost()).isEqualByComparingTo("5.0000");

        stock.applyEntry(new BigDecimal("10"), new BigDecimal("7.0000"));
        assertThat(stock.getQuantity()).isEqualByComparingTo("20");
        assertThat(stock.getAverageCost()).isEqualByComparingTo("6.0000");
    }

    @Test
    void saidaPreservaCustoMedio() {
        stock.applyEntry(new BigDecimal("10"), new BigDecimal("5.0000"));
        stock.applyExit(new BigDecimal("4"));

        assertThat(stock.getQuantity()).isEqualByComparingTo("6");
        assertThat(stock.getAverageCost()).isEqualByComparingTo("5.0000");
    }

    @Test
    void ajusteEmEstoqueZeradoAssumeCustoDeReferencia() {
        stock.applyAdjustment(new BigDecimal("3"), new BigDecimal("2.5000"));

        assertThat(stock.getQuantity()).isEqualByComparingTo("3");
        assertThat(stock.getAverageCost()).isEqualByComparingTo("2.5000");
    }

    @Test
    void ajusteSobreSaldoExistenteMantemCustoMedio() {
        stock.applyEntry(new BigDecimal("10"), new BigDecimal("5.0000"));
        stock.applyAdjustment(new BigDecimal("4"), new BigDecimal("9.0000"));

        assertThat(stock.getQuantity()).isEqualByComparingTo("4");
        assertThat(stock.getAverageCost()).isEqualByComparingTo("5.0000");
    }
}
