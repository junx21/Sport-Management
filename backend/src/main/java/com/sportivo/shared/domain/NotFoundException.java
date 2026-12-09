package com.sportivo.shared.domain;

/** The requested resource does not exist (HTTP 404). */
public class NotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(String resource, Object id) {
        super(resource + " " + id + " not found");
    }
}
