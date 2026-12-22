package com.firdauscollective.backend.core;

import com.firdauscollective.backend.core.exceptions.*;
import com.firdauscollective.backend.utils.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ApiResponse<ProblemDetail> handleNotFound(ResourceNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Resource Not Found");
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Resource Not Found", problem, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(ResourceAlreadyExistsException.class)
    public ApiResponse<ProblemDetail> handleConflict(ResourceAlreadyExistsException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Resource Conflict");
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Resource Conflict", problem, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(BadRequestException.class)
    public ApiResponse<ProblemDetail> handleBadRequest(BadRequestException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Bad Request");
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Bad Request", problem, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AssetUploadException.class)
    public ApiResponse<ProblemDetail> handleAssetUpload(AssetUploadException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
        problem.setTitle("Asset Upload Failed");
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Asset Upload Failed", problem, ex.getStatus());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<ProblemDetail> handleValidationErrors(MethodArgumentNotValidException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed for one or more fields");
        problem.setTitle("Invalid Request");

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));

        problem.setProperty("errors", errors);
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Validation Error", problem, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(UnauthorizedRequestException.class)
    public ApiResponse<ProblemDetail> handleUnauthorizedRequest(UnauthorizedRequestException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
        problem.setTitle("Unauthorized Request");
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Unauthorized Request", problem, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ApiResponse<ProblemDetail> handleInvalidCredentials(InvalidCredentialsException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
        problem.setTitle("Invalid Credentials Given");
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Invalid Credentials Given", problem, HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(ForbiddenRequestException.class)
    public ApiResponse<ProblemDetail> handleForbiddenRequest(ForbiddenRequestException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        problem.setTitle("Forbidden Request");
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Forbidden Request", problem, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(UnprocessableException.class)
    public ApiResponse<ProblemDetail> handleUnprocessableRequest(UnprocessableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        problem.setTitle("Unprocessable Request");
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Unprocessable Request", problem, HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<ProblemDetail> handleUnhandledException(Exception ex) {
        log.error("Unhandled exception", ex);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred"
        );
        problem.setTitle("Internal Server Error");
        problem.setProperty("timestamp", Instant.now());
        return new ApiResponse<>("Internal Server Error", problem, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
