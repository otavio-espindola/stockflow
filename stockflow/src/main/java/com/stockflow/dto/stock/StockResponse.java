package com.stockflow.dto.stock;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import com.stockflow.domain.Stock;

public record StockResponse(
        Long id,
        Long productId,
        String sku,
        String productName,
        Long warehouseId,
        String warehouseCode,
        String warehouseName,
        BigDecimal quantity,
        BigDecimal averageCost,
        BigDecimal totalValue,
        BigDecimal minStock,
        boolean lowStock,
        LocalDateTime updatedAt) {

    public static StockResponse from(Stock stock) {
        BigDecimal minStock = stock.getProduct().getMinStock();
        boolean lowStock = minStock.signum() > 0 && stock.getQuantity().compareTo(minStock) <= 0;

        return new StockResponse(
                stock.getId(),
                stock.getProduct().getId(),
                stock.getProduct().getSku(),
                stock.getProduct().getName(),
                stock.getWarehouse().getId(),
                stock.getWarehouse().getCode(),
                stock.getWarehouse().getName(),
                stock.getQuantity(),
                stock.getAverageCost(),
                stock.getQuantity().multiply(stock.getAverageCost()).setScale(4, RoundingMode.HALF_UP),
                minStock,
                lowStock,
                stock.getUpdatedAt());
    }
}
