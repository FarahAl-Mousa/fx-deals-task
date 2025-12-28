package com.bloomberg.fxdeals.unit.controller;

import com.bloomberg.fxdeals.exception.GlobalExceptionHandler;
import com.bloomberg.fxdeals.model.dto.ImportResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GlobalExceptionHandler Tests")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("Handle HttpMessageNotReadableException")
    void handleBadJson() {
        var input = new MockHttpInputMessage(new ByteArrayInputStream("bad".getBytes(StandardCharsets.UTF_8)));
        var ex = new HttpMessageNotReadableException("Invalid", input);

        ResponseEntity<ImportResponse> response = handler.handleBadRequest(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    @DisplayName("Handle ConstraintViolationException")
    void handleConstraintViolation() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        when(violation.getMessage()).thenReturn("must not be null");
        var ex = new ConstraintViolationException(Set.of(violation));

        ResponseEntity<ImportResponse> response = handler.handleConstraintViolation(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().getResults().get(0).getErrors().contains("must not be null"));
    }

    @Test
    @DisplayName("Handle MethodArgumentNotValidException")
    void handleMethodArgumentNotValid() {
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("dealRequest", "dealUniqueId", "dealUniqueId is required");
        when(bindingResult.getAllErrors()).thenReturn(List.of(fieldError));
        var ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ImportResponse> response = handler.handleValidation(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().getResults().get(0).getErrors().contains("dealUniqueId is required"));
    }

    @Test
    @DisplayName("Handle generic Exception")
    void handleGeneric() {
        var ex = new RuntimeException("Oops");

        ResponseEntity<ImportResponse> response = handler.handleException(ex);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }
}
