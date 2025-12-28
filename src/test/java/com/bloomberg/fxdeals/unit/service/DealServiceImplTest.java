package com.bloomberg.fxdeals.unit.service;

import com.bloomberg.fxdeals.model.dto.DealRequest;
import com.bloomberg.fxdeals.model.dto.DealResult;
import com.bloomberg.fxdeals.model.dto.ImportResponse;
import com.bloomberg.fxdeals.model.entity.Deal;
import com.bloomberg.fxdeals.model.enums.DealStatus;
import com.bloomberg.fxdeals.model.enums.ImportStatus;
import com.bloomberg.fxdeals.repository.DealRepository;
import com.bloomberg.fxdeals.service.DealServiceImpl;
import com.bloomberg.fxdeals.validation.DealValidator;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DealServiceImpl Tests")
class DealServiceImplTest {

    @Mock
    private DealRepository dealRepository;

    private DealServiceImpl dealService;

    @BeforeEach
    void setUp() {
        var validator = new DealValidator(Validation.buildDefaultValidatorFactory().getValidator());
        dealService = new DealServiceImpl(dealRepository, validator);
    }

    private DealRequest validRequest(String id) {
        return DealRequest.builder()
                .dealUniqueId(id)
                .fromCurrencyCode("USD")
                .toCurrencyCode("EUR")
                .dealTimestamp(LocalDateTime.now())
                .dealAmount(new BigDecimal("1000.00"))
                .build();
    }

    @Nested
    @DisplayName("Import Tests")
    class ImportTests {

        @Test
        @DisplayName("Should import valid deal successfully")
        void importValidDeal() {
            when(dealRepository.existsByDealUniqueId("FX-001")).thenReturn(false);
            when(dealRepository.save(any(Deal.class))).thenAnswer(i -> i.getArgument(0));

            ImportResponse response = dealService.importDeals(List.of(validRequest("FX-001")));

            assertEquals(ImportStatus.SUCCESS, response.getStatus());
            assertEquals(1, response.getSuccessCount());
            assertEquals(0, response.getFailedCount());
        }

        @Test
        @DisplayName("Should import multiple deals")
        void importMultipleDeals() {
            when(dealRepository.existsByDealUniqueId(anyString())).thenReturn(false);
            when(dealRepository.save(any(Deal.class))).thenAnswer(i -> i.getArgument(0));

            ImportResponse response = dealService.importDeals(List.of(
                    validRequest("FX-001"), validRequest("FX-002"), validRequest("FX-003")));

            assertEquals(ImportStatus.SUCCESS, response.getStatus());
            assertEquals(3, response.getSuccessCount());
        }

        @Test
        @DisplayName("Should return PARTIAL when some deals fail")
        void partialSuccess() {
            when(dealRepository.existsByDealUniqueId("FX-001")).thenReturn(false);
            when(dealRepository.save(any(Deal.class))).thenAnswer(i -> i.getArgument(0));

            ImportResponse response = dealService.importDeals(List.of(
                    validRequest("FX-001"),
                    DealRequest.builder().dealUniqueId("bad").build()));

            assertEquals(ImportStatus.PARTIAL, response.getStatus());
            assertEquals(1, response.getSuccessCount());
            assertEquals(1, response.getFailedCount());
        }

        @Test
        @DisplayName("Should return FAILED when all deals fail")
        void allFail() {
            ImportResponse response = dealService.importDeals(List.of(
                    DealRequest.builder().build(), DealRequest.builder().build()));

            assertEquals(ImportStatus.FAILED, response.getStatus());
            assertEquals(0, response.getSuccessCount());
            assertEquals(2, response.getFailedCount());
        }

        @Test
        @DisplayName("Should trim dealUniqueId")
        void trimDealId() {
            when(dealRepository.existsByDealUniqueId("FX-001")).thenReturn(false);
            when(dealRepository.save(any(Deal.class))).thenAnswer(i -> i.getArgument(0));

            dealService.importDeals(List.of(validRequest("  FX-001  ")));

            verify(dealRepository).existsByDealUniqueId("FX-001");
        }
    }

    @Nested
    @DisplayName("Deduplication Tests")
    class DeduplicationTests {

        @Test
        @DisplayName("Should reject duplicate")
        void rejectDuplicate() {
            when(dealRepository.existsByDealUniqueId("FX-001")).thenReturn(true);

            ImportResponse response = dealService.importDeals(List.of(validRequest("FX-001")));

            assertEquals(DealStatus.DUPLICATE, response.getResults().get(0).getStatus());
            verify(dealRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should handle mix of new and duplicate")
        void mixNewAndDuplicate() {
            when(dealRepository.existsByDealUniqueId("FX-001")).thenReturn(false);
            when(dealRepository.existsByDealUniqueId("FX-002")).thenReturn(true);
            when(dealRepository.save(any(Deal.class))).thenAnswer(i -> i.getArgument(0));

            ImportResponse response = dealService.importDeals(List.of(
                    validRequest("FX-001"), validRequest("FX-002")));

            assertEquals(ImportStatus.PARTIAL, response.getStatus());
            assertEquals(1, response.getSuccessCount());
            assertEquals(1, response.getFailedCount());
        }
    }

    @Nested
    @DisplayName("Validation Tests")
    class ValidationTests {

        @Test
        @DisplayName("Should return errors for invalid deal")
        void validationErrors() {
            DealRequest invalid = DealRequest.builder()
                    .dealUniqueId(null)
                    .fromCurrencyCode("bad")
                    .toCurrencyCode(null)
                    .dealAmount(new BigDecimal("-100"))
                    .build();

            ImportResponse response = dealService.importDeals(List.of(invalid));

            DealResult result = response.getResults().get(0);
            assertEquals(DealStatus.FAILED, result.getStatus());
            assertFalse(result.getErrors().isEmpty());
            verify(dealRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should use 'unknown' when dealUniqueId is null")
        void unknownDealId() {
            ImportResponse response = dealService.importDeals(List.of(DealRequest.builder().build()));
            assertEquals("unknown", response.getResults().get(0).getDealUniqueId());
        }
    }

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should handle save exception")
        void handleSaveException() {
            when(dealRepository.existsByDealUniqueId("FX-001")).thenReturn(false);
            when(dealRepository.save(any())).thenThrow(new RuntimeException("DB error"));

            ImportResponse response = dealService.importDeals(List.of(validRequest("FX-001")));

            assertEquals(DealStatus.FAILED, response.getResults().get(0).getStatus());
            assertTrue(response.getResults().get(0).getErrors().get(0).contains("Save failed"));
        }

        @Test
        @DisplayName("Should continue after one fails (no rollback)")
        void noRollback() {
            when(dealRepository.existsByDealUniqueId(anyString())).thenReturn(false);
            when(dealRepository.save(any(Deal.class)))
                    .thenAnswer(i -> i.getArgument(0))
                    .thenThrow(new RuntimeException("Error"))
                    .thenAnswer(i -> i.getArgument(0));

            ImportResponse response = dealService.importDeals(List.of(
                    validRequest("FX-001"), validRequest("FX-002"), validRequest("FX-003")));

            assertEquals(2, response.getSuccessCount());
            assertEquals(1, response.getFailedCount());
        }
    }

    @Nested
    @DisplayName("processDeal Tests")
    class ProcessDealTests {

        @Test
        @DisplayName("Should return success for valid")
        void success() {
            when(dealRepository.existsByDealUniqueId("FX-001")).thenReturn(false);
            when(dealRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            DealResult result = dealService.processDeal(validRequest("FX-001"));

            assertEquals(DealStatus.SUCCESS, result.getStatus());
        }

        @Test
        @DisplayName("Should return failed for invalid")
        void failed() {
            DealResult result = dealService.processDeal(DealRequest.builder().dealUniqueId("x").build());
            assertEquals(DealStatus.FAILED, result.getStatus());
        }

        @Test
        @DisplayName("Should return duplicate for existing")
        void duplicate() {
            when(dealRepository.existsByDealUniqueId("FX-001")).thenReturn(true);

            DealResult result = dealService.processDeal(validRequest("FX-001"));

            assertEquals(DealStatus.DUPLICATE, result.getStatus());
        }
    }
}
