package com.stockflow.exception;

/**
 * Violação de regra de negócio. Resulta em HTTP 422.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
