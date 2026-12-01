package com.stockflow.dto.movement;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import com.stockflow.domain.MovementType;
import com.stockflow.domain.StockMovement;

public record MovementResponse(
        Long id,
        MovementType type,
        String transferId,
        Long productId,
        String sku,
        String productName,
        Long warehouseId,
        String warehouseCode,
        String warehouseName,
        BigDecimal quantity,
        BigDecimal delta,
        BigDecimal balanceAfter,
        BigDecimal unitCost,
        BigDecimal totalCost,
        Long supplierId,
        String supplierName,
        String reason,
        String createdBy,
        LocalDateTime createdAt) {

    public static MovementResponse from(StockMovement movement) {
        return new MovementResponse(
                movement.getId(),
                movement.getType(),
                movement.getTransferId(),
                movement.getProduct().getId(),
                movement.getProduct().getSku(),
                movement.getProduct().getName(),
                movement.getWarehouse().getId(),
                movement.getWarehouse().getCode(),
                movement.getWarehouse().getName(),
                movement.getQuantity(),
                movement.getDelta(),
                movement.getBalanceAfter(),
                movement.getUnitCost(),
                movement.getQuantity().multiply(movement.getUnitCost()).setScale(4, RoundingMode.HALF_UP),
                movement.getSupplier() == null ? null : movement.getSupplier().getId(),
                movement.getSupplier() == null ? null : movement.getSupplier().getName(),
                movement.getReason(),
                movement.getCreatedBy(),
                movement.getCreatedAt());
    }
}
