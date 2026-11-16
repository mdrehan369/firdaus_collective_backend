package com.firdauscollective.backend.utils;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

public class ApiResponse<T> extends ResponseEntity<ApiResponse.Payload<T>> {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Standard API response envelope")
    public record Payload<T>(
            @Schema(description = "Whether the request succeeded", example = "true")
            boolean success,
            @Schema(description = "Human-readable result message", example = "Category created successfully!")
            String message,
            @Schema(description = "Response payload")
            T data,
            @Schema(description = "Error details when the request fails")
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
