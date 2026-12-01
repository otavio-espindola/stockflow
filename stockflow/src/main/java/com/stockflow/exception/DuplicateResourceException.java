package com.stockflow.exception;

/**
 * Conflito com um recurso existente, como SKU ou CNPJ duplicado. Resulta em HTTP 409.
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
