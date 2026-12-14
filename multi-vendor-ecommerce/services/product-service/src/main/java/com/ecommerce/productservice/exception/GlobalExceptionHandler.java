package com.ecommerce.productservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;



    @RestControllerAdvice
    public class GlobalExceptionHandler {

        @ExceptionHandler(ApiException.class)
        public ResponseEntity<ApiErrorResponse> handleApiException(
                ApiException ex, HttpServletRequest request) {
            return buildResponse(ex.getStatus(), ex.getMessage(), request, null);
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiErrorResponse> handleValidation(
                MethodArgumentNotValidException ex, HttpServletRequest request) {
            Map<String, String> errors = new LinkedHashMap<>();
            for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
                errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
            }
            return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
        }

        @ExceptionHandler(MissingRequestHeaderException.class)
        public ResponseEntity<ApiErrorResponse> handleMissingHeader(
                MissingRequestHeaderException ex, HttpServletRequest request) {
            if ("X-User-Id".equalsIgnoreCase(ex.getHeaderName())) {
                return buildResponse(HttpStatus.UNAUTHORIZED, "Missing authenticated user header", request, null);
            }
            return buildResponse(HttpStatus.BAD_REQUEST, "Missing required header: " + ex.getHeaderName(), request, null);
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiErrorResponse> handleUnexpected(
                Exception ex, HttpServletRequest request) {
            return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", request, null);
        }

        private ResponseEntity<ApiErrorResponse> buildResponse(
                HttpStatus status,
                String message,
                HttpServletRequest request,
                Map<String, String> validationErrors) {

            String correlationId = request.getHeader("X-Correlation-Id");
            if (correlationId == null || correlationId.isBlank()) {
                correlationId = "req-" + UUID.randomUUID().toString().substring(0, 8);
            }

            ApiErrorResponse body = new ApiErrorResponse(
                    Instant.now(),
                    status.value(),
                    status.getReasonPhrase(),
                    message,
                    request.getRequestURI(),
                    correlationId,
                    validationErrors
            );
            return ResponseEntity.status(status).body(body);
        }
    }

