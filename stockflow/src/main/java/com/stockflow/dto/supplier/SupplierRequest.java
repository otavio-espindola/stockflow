package com.stockflow.dto.supplier;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 150, message = "Nome deve ter no máximo 150 caracteres")
        String name,

        @NotBlank(message = "CNPJ é obrigatório")
        @Size(max = 18, message = "CNPJ inválido")
        String document,

        @Email(message = "E-mail inválido")
        @Size(max = 180, message = "E-mail deve ter no máximo 180 caracteres")
        String email,

        @Size(max = 30, message = "Telefone deve ter no máximo 30 caracteres")
        String phone,

        @Size(max = 255, message = "Endereço deve ter no máximo 255 caracteres")
        String address) {

    public SupplierRequest {
        name = name == null ? null : name.trim();
        email = email == null || email.isBlank() ? null : email.trim().toLowerCase();
        phone = phone == null || phone.isBlank() ? null : phone.trim();
        address = address == null || address.isBlank() ? null : address.trim();
    }
}
