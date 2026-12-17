package com.sportivo.shared.domain;

/**
 * A business rule of a use case has been broken (HTTP 422).
 * The code is stable so that the front end can translate it (NFR-U3).
 */
public class BusinessRuleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessRuleException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
