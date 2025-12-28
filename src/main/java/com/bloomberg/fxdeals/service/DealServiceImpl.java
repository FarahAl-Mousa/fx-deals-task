package com.bloomberg.fxdeals.service;

import com.bloomberg.fxdeals.model.dto.DealRequest;
import com.bloomberg.fxdeals.model.dto.DealResult;
import com.bloomberg.fxdeals.model.dto.ImportResponse;
import com.bloomberg.fxdeals.model.entity.Deal;
import com.bloomberg.fxdeals.repository.DealRepository;
import com.bloomberg.fxdeals.validation.DealValidator;
import com.bloomberg.fxdeals.validation.ValidationResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DealServiceImpl implements DealService {

    private final DealRepository dealRepository;
    private final DealValidator dealValidator;

    @Override
    public ImportResponse importDeals(List<DealRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return ImportResponse.error("Request list cannot be empty");
        }
        log.info("Starting import of {} deals", requests.size());
        List<DealResult> results = requests.stream().map(this::processDeal).toList();
        ImportResponse response = ImportResponse.fromResults(results);
        log.info("Import completed - Success: {}, Failed: {}", response.getSuccessCount(), response.getFailedCount());
        return response;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public DealResult processDeal(DealRequest request) {
        String dealId = request.getDealUniqueId() != null ? request.getDealUniqueId().trim() : "unknown";
        log.debug("Processing deal: {}", dealId);

        ValidationResult validation = dealValidator.validate(request);
        log.debug("Deal {} validation result: {}", dealId, validation.isValid());
        if (!validation.isValid()) {
            log.warn("Validation failed for deal {} with {} errors", dealId, validation.getErrors().size());
            return DealResult.failed(dealId, validation.getErrors());
        }

        if (dealRepository.existsByDealUniqueId(dealId)) {
            log.warn("Duplicate deal detected: {}", dealId);
            return DealResult.duplicate(dealId);
        }

        try {
            dealRepository.save(Deal.builder()
                    .dealUniqueId(dealId)
                    .fromCurrencyCode(request.getFromCurrencyCode())
                    .toCurrencyCode(request.getToCurrencyCode())
                    .dealTimestamp(request.getDealTimestamp())
                    .dealAmount(request.getDealAmount())
                    .build());
            log.info("Deal {} saved to database", dealId);
            return DealResult.success(dealId);
        } catch (Exception e) {
            log.error("Failed to save deal {}: {}", dealId, e.getMessage(), e);
            return DealResult.failed(dealId, List.of("Save failed: " + e.getMessage()));
        }
    }
}
