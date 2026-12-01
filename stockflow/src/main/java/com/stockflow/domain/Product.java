package com.stockflow.domain;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "products")
public class Product extends AuditableEntity {

    @Column(nullable = false, length = 60, unique = true)
    private String sku;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UnitOfMeasure unit;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "min_stock", nullable = false, precision = 19, scale = 3)
    private BigDecimal minStock = BigDecimal.ZERO;

    @Column(name = "last_unit_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal lastUnitCost = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean active = true;

    protected Product() {
    }

    public Product(String sku, String name, String description, UnitOfMeasure unit, Category category,
            BigDecimal minStock, BigDecimal lastUnitCost) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.unit = unit;
        this.category = category;
        this.minStock = minStock;
        this.lastUnitCost = lastUnitCost;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public UnitOfMeasure getUnit() {
        return unit;
    }

    public void setUnit(UnitOfMeasure unit) {
        this.unit = unit;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public BigDecimal getMinStock() {
        return minStock;
    }

    public void setMinStock(BigDecimal minStock) {
        this.minStock = minStock;
    }

    public BigDecimal getLastUnitCost() {
        return lastUnitCost;
    }

    public void setLastUnitCost(BigDecimal lastUnitCost) {
        this.lastUnitCost = lastUnitCost;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
