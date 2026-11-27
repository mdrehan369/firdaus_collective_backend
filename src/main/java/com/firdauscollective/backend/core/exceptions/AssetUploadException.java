package com.firdauscollective.backend.core.exceptions;

import org.springframework.http.HttpStatus;

public class AssetUploadException extends RuntimeException {

    private final HttpStatus status;

    public AssetUploadException(String message, HttpStatus status) {
        this(message, status, null);
    }

    public AssetUploadException(String message, HttpStatus status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
