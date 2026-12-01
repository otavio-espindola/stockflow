package com.stockflow.dto.warehouse;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WarehouseRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 120, message = "Nome deve ter no máximo 120 caracteres")
        String name,

        @NotBlank(message = "Código é obrigatório")
        @Pattern(regexp = "[A-Za-z0-9._-]{1,40}", message = "Código deve conter apenas letras, números, ponto, hífen ou sublinhado")
        String code,

        @Size(max = 255, message = "Endereço deve ter no máximo 255 caracteres")
        String address) {

    public WarehouseRequest {
        name = name == null ? null : name.trim();
        address = address == null || address.isBlank() ? null : address.trim();
    }
}
