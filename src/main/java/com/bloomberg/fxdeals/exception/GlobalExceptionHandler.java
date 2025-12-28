package com.bloomberg.fxdeals.exception;

import com.bloomberg.fxdeals.model.dto.ImportResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ImportResponse> handleBadRequest(HttpMessageNotReadableException ex) {
        log.warn("Invalid JSON format: {}", ex.getMessage());
        return ResponseEntity.badRequest().body(ImportResponse.error("Invalid JSON format"));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ImportResponse> handleConstraintViolation(ConstraintViolationException ex) {
        List<String> errors = ex.getConstraintViolations().stream().map(ConstraintViolation::getMessage).toList();
        log.warn("Constraint violation with {} errors: {}", errors.size(), errors);
        return ResponseEntity.badRequest().body(ImportResponse.errors(errors));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ImportResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<String> errors = ex.getBindingResult().getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage).toList();
        log.warn("Invalid request body with {} errors: {}", errors.size(), errors);
        return ResponseEntity.badRequest().body(ImportResponse.errors(errors));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ImportResponse> handleException(Exception ex) {
        log.error("Unexpected error occurred", ex);
        return ResponseEntity.internalServerError().body(ImportResponse.error("Internal server error"));
    }
}
