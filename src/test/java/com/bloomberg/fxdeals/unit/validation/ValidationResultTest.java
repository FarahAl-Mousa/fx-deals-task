package com.bloomberg.fxdeals.unit.validation;

import com.bloomberg.fxdeals.validation.ValidationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ValidationResult Tests")
class ValidationResultTest {

    @Test
    @DisplayName("New ValidationResult should be valid with no errors")
    void newValidationResultShouldBeValid() {
        ValidationResult result = new ValidationResult();

        assertTrue(result.isValid());
        assertTrue(result.getErrors().isEmpty());
    }

    @Test
    @DisplayName("Should become invalid after adding an error")
    void shouldBecomeInvalidAfterAddingError() {
        ValidationResult result = new ValidationResult();
        result.addError("Test error");

        assertFalse(result.isValid());
        assertEquals(1, result.getErrors().size());
        assertEquals("Test error", result.getErrors().get(0));
    }

    @Test
    @DisplayName("Should support multiple errors")
    void shouldSupportMultipleErrors() {
        ValidationResult result = new ValidationResult();
        result.addError("Error 1");
        result.addError("Error 2");
        result.addError("Error 3");

        assertFalse(result.isValid());
        assertEquals(3, result.getErrors().size());
    }

    @Test
    @DisplayName("getErrors should return unmodifiable list")
    void getErrorsShouldReturnUnmodifiableList() {
        ValidationResult result = new ValidationResult();
        result.addError("Error");

        List<String> errors = result.getErrors();

        assertThrows(UnsupportedOperationException.class, () -> errors.add("New Error"));
    }
}
