package com.stockflow.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

@Entity
@Table(name = "stocks", uniqueConstraints = {
        @UniqueConstraint(name = "uk_stocks_product_warehouse", columnNames = { "product_id", "warehouse_id" })
})
public class Stock extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Column(nullable = false, precision = 19, scale = 3)
    private BigDecimal quantity = BigDecimal.ZERO;

    @Column(name = "average_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal averageCost = BigDecimal.ZERO;

    @Version
    @Column(nullable = false)
    private Long version;

    protected Stock() {
    }

    public Stock(Product product, Warehouse warehouse) {
        this.product = product;
        this.warehouse = warehouse;
        this.quantity = BigDecimal.ZERO;
        this.averageCost = BigDecimal.ZERO;
    }

    /**
     * Aplica uma entrada recalculando o custo médio ponderado.
     */
    public void applyEntry(BigDecimal entryQuantity, BigDecimal unitCost) {
        BigDecimal currentValue = quantity.multiply(averageCost);
        BigDecimal incomingValue = entryQuantity.multiply(unitCost);
        BigDecimal newQuantity = quantity.add(entryQuantity);

        this.quantity = newQuantity;
        if (newQuantity.signum() > 0) {
            this.averageCost = currentValue.add(incomingValue)
                    .divide(newQuantity, 4, RoundingMode.HALF_UP);
        }
    }

    /**
     * A saída preserva o custo médio. A validação de saldo é feita no serviço.
     */
    public void applyExit(BigDecimal exitQuantity) {
        this.quantity = this.quantity.subtract(exitQuantity);
    }

    /**
     * Ajuste define o novo saldo. Se o estoque estava zerado, assume o custo informado.
     */
    public void applyAdjustment(BigDecimal newQuantity, BigDecimal fallbackUnitCost) {
        if (this.quantity.signum() == 0 && newQuantity.signum() > 0) {
            this.averageCost = fallbackUnitCost;
        }
        this.quantity = newQuantity;
    }

    public Product getProduct() {
        return product;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getAverageCost() {
        return averageCost;
    }

    public Long getVersion() {
        return version;
    }
}
