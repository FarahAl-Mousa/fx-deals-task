package com.bloomberg.fxdeals.unit.validation;

import com.bloomberg.fxdeals.model.dto.DealRequest;
import com.bloomberg.fxdeals.validation.DealValidator;
import com.bloomberg.fxdeals.validation.ValidationResult;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DealValidator Tests")
class DealValidatorTest {

    private DealValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DealValidator(Validation.buildDefaultValidatorFactory().getValidator());
    }

    private DealRequest.DealRequestBuilder validRequest() {
        return DealRequest.builder()
                .dealUniqueId("FX-001")
                .fromCurrencyCode("USD")
                .toCurrencyCode("EUR")
                .dealTimestamp(LocalDateTime.now())
                .dealAmount(new BigDecimal("1000.00"));
    }

    @Nested
    @DisplayName("Valid Requests")
    class ValidRequests {

        @Test
        @DisplayName("Valid deal passes")
        void validDeal() {
            ValidationResult result = validator.validate(validRequest().build());
            assertTrue(result.isValid());
        }

        @Test
        @DisplayName("Min amount passes")
        void minAmount() {
            ValidationResult result = validator.validate(validRequest().dealAmount(new BigDecimal("0.01")).build());
            assertTrue(result.isValid());
        }

        @Test
        @DisplayName("Large amount passes")
        void largeAmount() {
            ValidationResult result = validator.validate(validRequest().dealAmount(new BigDecimal("999999999999.99")).build());
            assertTrue(result.isValid());
        }

        @Test
        @DisplayName("DealUniqueId with spaces passes")
        void dealIdWithSpaces() {
            ValidationResult result = validator.validate(validRequest().dealUniqueId("  FX-001  ").build());
            assertTrue(result.isValid());
        }
    }

    @Nested
    @DisplayName("DealUniqueId Validation")
    class DealUniqueIdValidation {

        @Test
        @DisplayName("Null fails")
        void nullFails() {
            ValidationResult result = validator.validate(validRequest().dealUniqueId(null).build());
            assertFalse(result.isValid());
            assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("dealUniqueId")));
        }

        @Test
        @DisplayName("Empty fails")
        void emptyFails() {
            ValidationResult result = validator.validate(validRequest().dealUniqueId("").build());
            assertFalse(result.isValid());
        }

        @Test
        @DisplayName("Blank fails")
        void blankFails() {
            ValidationResult result = validator.validate(validRequest().dealUniqueId("   ").build());
            assertFalse(result.isValid());
        }
    }

    @Nested
    @DisplayName("Currency Code Validation")
    class CurrencyCodeValidation {

        @Test
        @DisplayName("Null fromCurrencyCode fails")
        void nullFromCurrency() {
            ValidationResult result = validator.validate(validRequest().fromCurrencyCode(null).build());
            assertFalse(result.isValid());
            assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("fromCurrencyCode")));
        }

        @Test
        @DisplayName("Null toCurrencyCode fails")
        void nullToCurrency() {
            ValidationResult result = validator.validate(validRequest().toCurrencyCode(null).build());
            assertFalse(result.isValid());
            assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("toCurrencyCode")));
        }

        @Test
        @DisplayName("Lowercase fails")
        void lowercaseFails() {
            ValidationResult result = validator.validate(validRequest().fromCurrencyCode("usd").build());
            assertFalse(result.isValid());
        }

        @Test
        @DisplayName("Wrong length fails")
        void wrongLengthFails() {
            ValidationResult result = validator.validate(validRequest().fromCurrencyCode("US").build());
            assertFalse(result.isValid());
        }

        @Test
        @DisplayName("Numbers fail")
        void numbersFail() {
            ValidationResult result = validator.validate(validRequest().toCurrencyCode("123").build());
            assertFalse(result.isValid());
        }
    }

    @Nested
    @DisplayName("Timestamp Validation")
    class TimestampValidation {

        @Test
        @DisplayName("Null fails")
        void nullFails() {
            ValidationResult result = validator.validate(validRequest().dealTimestamp(null).build());
            assertFalse(result.isValid());
            assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("dealTimestamp")));
        }

        @Test
        @DisplayName("Past timestamp passes")
        void pastPasses() {
            ValidationResult result = validator.validate(validRequest().dealTimestamp(LocalDateTime.now().minusDays(365)).build());
            assertTrue(result.isValid());
        }

        @Test
        @DisplayName("Future timestamp passes")
        void futurePasses() {
            ValidationResult result = validator.validate(validRequest().dealTimestamp(LocalDateTime.now().plusDays(1)).build());
            assertTrue(result.isValid());
        }
    }

    @Nested
    @DisplayName("Amount Validation")
    class AmountValidation {

        @Test
        @DisplayName("Null fails")
        void nullFails() {
            ValidationResult result = validator.validate(validRequest().dealAmount(null).build());
            assertFalse(result.isValid());
            assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("dealAmount")));
        }

        @Test
        @DisplayName("Zero fails")
        void zeroFails() {
            ValidationResult result = validator.validate(validRequest().dealAmount(BigDecimal.ZERO).build());
            assertFalse(result.isValid());
            assertTrue(result.getErrors().stream().anyMatch(e -> e.contains("greater than zero")));
        }

        @Test
        @DisplayName("Negative fails")
        void negativeFails() {
            ValidationResult result = validator.validate(validRequest().dealAmount(new BigDecimal("-100")).build());
            assertFalse(result.isValid());
        }
    }

    @Nested
    @DisplayName("Multiple Errors")
    class MultipleErrors {

        @Test
        @DisplayName("All null collects 5 errors")
        void allNullErrors() {
            ValidationResult result = validator.validate(DealRequest.builder().build());
            assertFalse(result.isValid());
            assertEquals(5, result.getErrors().size());
        }

        @Test
        @DisplayName("Multiple format errors collected")
        void multipleFormatErrors() {
            DealRequest request = DealRequest.builder()
                    .dealUniqueId("   ")
                    .fromCurrencyCode("invalid")
                    .toCurrencyCode("x")
                    .dealTimestamp(LocalDateTime.now())
                    .dealAmount(new BigDecimal("-50"))
                    .build();

            ValidationResult result = validator.validate(request);

            assertFalse(result.isValid());
            assertTrue(result.getErrors().size() >= 3);
        }
    }
}
