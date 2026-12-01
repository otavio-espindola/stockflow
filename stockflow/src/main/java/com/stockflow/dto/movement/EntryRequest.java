package com.stockflow.dto.movement;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EntryRequest(
        @NotNull(message = "Produto é obrigatório")
        Long productId,

        @NotNull(message = "Depósito é obrigatório")
        Long warehouseId,

        @NotNull(message = "Quantidade é obrigatória")
        @DecimalMin(value = "0.001", message = "Quantidade deve ser maior que zero")
        @Digits(integer = 15, fraction = 3, message = "Quantidade inválida")
        BigDecimal quantity,

        @DecimalMin(value = "0", message = "Custo unitário não pode ser negativo")
        @Digits(integer = 15, fraction = 4, message = "Custo unitário inválido")
        BigDecimal unitCost,

        Long supplierId,

        @Size(max = 255, message = "Observação deve ter no máximo 255 caracteres")
        String note) {

    public EntryRequest {
        note = note == null || note.isBlank() ? null : note.trim();
    }
}
