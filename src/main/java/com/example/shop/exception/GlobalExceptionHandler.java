package com.example.shop.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    public record ApiError(int status, String message, Map<String, String> details, LocalDateTime timestamp) {}

    @ExceptionHandler(MethodArgumentNotValidException.class)          // 400
    public ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
        Map<String, String> fields = new HashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> fields.put(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(new ApiError(400, "Validation error", fields, LocalDateTime.now()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)         // 400
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest()
                .body(new ApiError(400, "Malformed request body", Map.of(), LocalDateTime.now()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)     // 400
    public ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest()
                .body(new ApiError(400, "Invalid parameter: " + e.getName(), Map.of(), LocalDateTime.now()));
    }

    @ExceptionHandler(NotFoundException.class)                       // 404
    public ResponseEntity<ApiError> notFound(NotFoundException e) {
        return ResponseEntity.status(404)
                .body(new ApiError(404, e.getMessage(), Map.of(), LocalDateTime.now()));
    }

    @ExceptionHandler(ConflictException.class)                       // 409
    public ResponseEntity<ApiError> conflict(ConflictException e) {
        return ResponseEntity.status(409)
                .body(new ApiError(409, e.getMessage(), Map.of(), LocalDateTime.now()));
    }
}