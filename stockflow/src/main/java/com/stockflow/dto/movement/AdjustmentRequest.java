package com.stockflow.dto.movement;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdjustmentRequest(
        @NotNull(message = "Produto é obrigatório")
        Long productId,

        @NotNull(message = "Depósito é obrigatório")
        Long warehouseId,

        @NotNull(message = "Novo saldo é obrigatório")
        @DecimalMin(value = "0", message = "Novo saldo não pode ser negativo")
        @Digits(integer = 15, fraction = 3, message = "Novo saldo inválido")
        BigDecimal newQuantity,

        @NotBlank(message = "Motivo é obrigatório")
        @Size(max = 255, message = "Motivo deve ter no máximo 255 caracteres")
        String reason) {

    public AdjustmentRequest {
        reason = reason == null ? null : reason.trim();
    }
}
