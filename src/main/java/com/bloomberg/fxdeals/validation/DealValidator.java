package com.bloomberg.fxdeals.validation;

import com.bloomberg.fxdeals.model.dto.DealRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class DealValidator {
    private final Validator validator;

    public ValidationResult validate(DealRequest request) {
        log.debug("Validating deal: {}", request.getDealUniqueId());
        ValidationResult result = new ValidationResult();

        Set<ConstraintViolation<DealRequest>> violations = validator.validate(request);
        violations.forEach(v -> result.addError(v.getMessage()));

        if (!result.isValid()) {
            log.warn("Validation failed for deal {} with {} errors", request.getDealUniqueId(), result.getErrors().size());
        } else {
            log.debug("Deal {} validation passed", request.getDealUniqueId());
        }

        return result;
    }
}
