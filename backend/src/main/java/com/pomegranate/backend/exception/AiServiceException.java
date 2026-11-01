package com.pomegranate.backend.exception;

import org.springframework.http.HttpStatus;

public class AiServiceException extends RuntimeException {

    private final HttpStatus status;

    public AiServiceException(String message) {
        super(message);
        this.status = HttpStatus.SERVICE_UNAVAILABLE;
    }

    public AiServiceException(String message, HttpStatus status) {
        super(message);
        this.status = status != null ? status : HttpStatus.SERVICE_UNAVAILABLE;
    }

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
        this.status = HttpStatus.SERVICE_UNAVAILABLE;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
