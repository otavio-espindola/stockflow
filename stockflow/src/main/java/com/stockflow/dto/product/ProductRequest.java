package com.stockflow.dto.product;

import java.math.BigDecimal;

import com.stockflow.domain.UnitOfMeasure;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductRequest(
        @NotBlank(message = "SKU é obrigatório")
        @Pattern(regexp = "[A-Za-z0-9._-]{1,60}", message = "SKU deve conter apenas letras, números, ponto, hífen ou sublinhado")
        String sku,

        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 150, message = "Nome deve ter no máximo 150 caracteres")
        String name,

        @Size(max = 500, message = "Descrição deve ter no máximo 500 caracteres")
        String description,

        @NotNull(message = "Unidade é obrigatória")
        UnitOfMeasure unit,

        @NotNull(message = "Categoria é obrigatória")
        Long categoryId,

        @NotNull(message = "Estoque mínimo é obrigatório")
        @DecimalMin(value = "0", message = "Estoque mínimo não pode ser negativo")
        @Digits(integer = 15, fraction = 3, message = "Estoque mínimo inválido")
        BigDecimal minStock,

        @DecimalMin(value = "0", message = "Custo unitário não pode ser negativo")
        @Digits(integer = 15, fraction = 4, message = "Custo unitário inválido")
        BigDecimal lastUnitCost) {

    public ProductRequest {
        sku = sku == null ? null : sku.trim();
        name = name == null ? null : name.trim();
        description = description == null || description.isBlank() ? null : description.trim();
    }
}
