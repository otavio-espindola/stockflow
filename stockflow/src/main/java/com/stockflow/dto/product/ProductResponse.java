package com.stockflow.dto.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.stockflow.domain.Product;
import com.stockflow.domain.UnitOfMeasure;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        UnitOfMeasure unit,
        Long categoryId,
        String categoryName,
        BigDecimal minStock,
        BigDecimal lastUnitCost,
        BigDecimal totalStock,
        boolean lowStock,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ProductResponse from(Product product, BigDecimal totalStock) {
        BigDecimal stock = totalStock == null ? BigDecimal.ZERO : totalStock;
        boolean lowStock = product.getMinStock().signum() > 0 && stock.compareTo(product.getMinStock()) <= 0;

        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getUnit(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getMinStock(),
                product.getLastUnitCost(),
                stock,
                lowStock,
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }
}
