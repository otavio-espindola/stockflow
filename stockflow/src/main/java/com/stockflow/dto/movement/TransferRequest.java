package com.stockflow.dto.movement;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransferRequest(
        @NotNull(message = "Produto é obrigatório")
        Long productId,

        @NotNull(message = "Depósito de origem é obrigatório")
        Long sourceWarehouseId,

        @NotNull(message = "Depósito de destino é obrigatório")
        Long destinationWarehouseId,

        @NotNull(message = "Quantidade é obrigatória")
        @DecimalMin(value = "0.001", message = "Quantidade deve ser maior que zero")
        @Digits(integer = 15, fraction = 3, message = "Quantidade inválida")
        BigDecimal quantity,

        @Size(max = 255, message = "Observação deve ter no máximo 255 caracteres")
        String note) {

    public TransferRequest {
        note = note == null || note.isBlank() ? null : note.trim();
    }
}
