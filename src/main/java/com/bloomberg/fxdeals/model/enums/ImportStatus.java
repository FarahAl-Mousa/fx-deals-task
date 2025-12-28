package com.bloomberg.fxdeals.model.enums;

import org.springframework.http.HttpStatus;

public enum ImportStatus {
    SUCCESS(HttpStatus.OK),
    PARTIAL(HttpStatus.MULTI_STATUS),
    FAILED(HttpStatus.BAD_REQUEST);

    private final HttpStatus httpStatus;

    ImportStatus(HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }

    public HttpStatus httpStatus() {
        return httpStatus;
    }
}
