package com.bloomberg.fxdeals.integration;

import com.bloomberg.fxdeals.model.dto.DealRequest;
import com.bloomberg.fxdeals.model.dto.ImportResponse;
import com.bloomberg.fxdeals.model.entity.Deal;
import com.bloomberg.fxdeals.model.enums.DealStatus;
import com.bloomberg.fxdeals.model.enums.ImportStatus;
import com.bloomberg.fxdeals.repository.DealRepository;
import com.bloomberg.fxdeals.service.DealService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Testcontainers
@DisplayName("Deal Integration Tests")
class DealIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("fxdeals_test")
            .withUsername("test")
            .withPassword("test");
    @Autowired
    private DealService dealService;
    @Autowired
    private DealRepository dealRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @BeforeEach
    void setUp() {
        dealRepository.deleteAll();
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
    @DisplayName("Persistence")
    class PersistenceTests {

        @Test
        @DisplayName("Persist deal to database")
        void persistDeal() {
            ImportResponse response = dealService.importDeals(List.of(validRequest("FX-001")));

            assertEquals(ImportStatus.SUCCESS, response.getStatus());
            Deal saved = dealRepository.findById("FX-001").orElseThrow();
            assertEquals("USD", saved.getFromCurrencyCode());
            assertEquals("EUR", saved.getToCurrencyCode());
            assertNotNull(saved.getCreatedAt());
        }

        @Test
        @DisplayName("Persist multiple deals")
        void persistMultiple() {
            dealService.importDeals(List.of(validRequest("FX-001"), validRequest("FX-002")));
            assertEquals(2, dealRepository.count());
        }
    }

    @Nested
    @DisplayName("Deduplication")
    class DeduplicationTests {

        @Test
        @DisplayName("Prevent duplicate imports")
        void preventDuplicate() {
            dealService.importDeals(List.of(validRequest("FX-001")));

            ImportResponse second = dealService.importDeals(List.of(validRequest("FX-001")));

            assertEquals(ImportStatus.FAILED, second.getStatus());
            assertEquals(DealStatus.DUPLICATE, second.getResults().get(0).getStatus());
            assertEquals(1, dealRepository.count());
        }

        @Test
        @DisplayName("Import new after duplicate rejection")
        void importAfterDuplicate() {
            dealService.importDeals(List.of(validRequest("FX-001")));

            ImportResponse response = dealService.importDeals(List.of(
                    validRequest("FX-001"), validRequest("FX-002")));

            assertEquals(ImportStatus.PARTIAL, response.getStatus());
            assertEquals(2, dealRepository.count());
        }
    }

    @Nested
    @DisplayName("Partial Success (No Rollback)")
    class PartialSuccessTests {

        @Test
        @DisplayName("Import valid, reject invalid")
        void partialSuccess() {
            ImportResponse response = dealService.importDeals(List.of(
                    validRequest("FX-001"),
                    DealRequest.builder().dealUniqueId("bad").build(),
                    validRequest("FX-003")));

            assertEquals(ImportStatus.PARTIAL, response.getStatus());
            assertEquals(2, response.getSuccessCount());
            assertEquals(1, response.getFailedCount());
            assertEquals(2, dealRepository.count());
        }

        @Test
        @DisplayName("No rollback when some fail")
        void noRollback() {
            ImportResponse response = dealService.importDeals(List.of(
                    validRequest("FX-001"),
                    DealRequest.builder().build(),
                    validRequest("FX-002")));

            assertEquals(DealStatus.SUCCESS, response.getResults().get(0).getStatus());
            assertEquals(DealStatus.FAILED, response.getResults().get(1).getStatus());
            assertEquals(DealStatus.SUCCESS, response.getResults().get(2).getStatus());
            assertEquals(2, dealRepository.count());
        }
    }

    @Nested
    @DisplayName("Data Integrity")
    class DataIntegrityTests {

        @Test
        @DisplayName("Preserve amount precision")
        void amountPrecision() {
            DealRequest req = DealRequest.builder()
                    .dealUniqueId("FX-001")
                    .fromCurrencyCode("USD")
                    .toCurrencyCode("EUR")
                    .dealTimestamp(LocalDateTime.now())
                    .dealAmount(new BigDecimal("123456789.1234"))
                    .build();

            dealService.importDeals(List.of(req));

            Deal saved = dealRepository.findById("FX-001").orElseThrow();
            assertEquals(new BigDecimal("123456789.1234"), saved.getDealAmount());
        }

        @Test
        @DisplayName("Preserve timestamp")
        void timestamp() {
            LocalDateTime ts = LocalDateTime.of(2024, 1, 15, 10, 30, 45);
            DealRequest req = DealRequest.builder()
                    .dealUniqueId("FX-001")
                    .fromCurrencyCode("USD")
                    .toCurrencyCode("EUR")
                    .dealTimestamp(ts)
                    .dealAmount(new BigDecimal("1000.00"))
                    .build();

            dealService.importDeals(List.of(req));

            Deal saved = dealRepository.findById("FX-001").orElseThrow();
            assertEquals(ts, saved.getDealTimestamp());
        }
    }
}
