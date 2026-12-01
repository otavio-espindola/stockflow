package com.stockflow.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

import com.stockflow.exception.BusinessException;

public final class Normalizer {

    private Normalizer() {
    }

    public static String sku(String value) {
        return value == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    public static String code(String value) {
        return value == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    public static String email(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    public static String text(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public static String document(String value) {
        if (value == null) {
            throw new BusinessException("CNPJ é obrigatório");
        }
        String digits = value.replaceAll("\\D", "");
        if (digits.length() != 14) {
            throw new BusinessException("CNPJ deve conter exatamente 14 dígitos");
        }
        return digits;
    }

    public static BigDecimal quantity(BigDecimal value) {
        if (value == null) {
            throw new BusinessException("Quantidade é obrigatória");
        }
        BigDecimal normalized = value.setScale(3, RoundingMode.HALF_UP);
        if (normalized.signum() < 0) {
            throw new BusinessException("Quantidade não pode ser negativa");
        }
        return normalized;
    }

    public static BigDecimal cost(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        BigDecimal normalized = value.setScale(4, RoundingMode.HALF_UP);
        if (normalized.signum() < 0) {
            throw new BusinessException("Custo não pode ser negativo");
        }
        return normalized;
    }
}
