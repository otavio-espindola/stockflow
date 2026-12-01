package com.stockflow.dto.movement;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ExitRequest(
        @NotNull(message = "Produto é obrigatório")
        Long productId,

        @NotNull(message = "Depósito é obrigatório")
        Long warehouseId,

        @NotNull(message = "Quantidade é obrigatória")
        @DecimalMin(value = "0.001", message = "Quantidade deve ser maior que zero")
        @Digits(integer = 15, fraction = 3, message = "Quantidade inválida")
        BigDecimal quantity,

        @NotBlank(message = "Motivo é obrigatório")
        @Size(max = 255, message = "Motivo deve ter no máximo 255 caracteres")
        String reason) {

    public ExitRequest {
        reason = reason == null ? null : reason.trim();
    }
}
