package com.stockflow.dto.warehouse;

import java.time.LocalDateTime;

import com.stockflow.domain.Warehouse;

public record WarehouseResponse(
        Long id,
        String name,
        String code,
        String address,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static WarehouseResponse from(Warehouse warehouse) {
        return new WarehouseResponse(
                warehouse.getId(),
                warehouse.getName(),
                warehouse.getCode(),
                warehouse.getAddress(),
                warehouse.isActive(),
                warehouse.getCreatedAt(),
                warehouse.getUpdatedAt());
    }
}
