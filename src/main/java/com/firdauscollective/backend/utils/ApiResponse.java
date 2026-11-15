package com.firdauscollective.backend.utils;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.Map;

public class ApiResponse<T> extends ResponseEntity<ApiResponse.Payload<T>> {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Payload<T>(
            boolean success,
            String message,
            T data,
            ProblemDetail errors
    ) {}

    public ApiResponse(HttpStatus status, String message, T body) {
        super(
                new Payload<>(
                        !status.isError(),
                        message,
                        body,
                        null
                ),
                status
        );
    }

    public ApiResponse(String message, HttpStatus status) {
        this(status, message, null);
    }

    public ApiResponse(String message, ProblemDetail errors, HttpStatus status) {
        super(
                new Payload<>(
                        false,
                        message,
                        null,
                        errors
                ),
                status
        );
    }

}
