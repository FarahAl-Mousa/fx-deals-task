package com.bloomberg.fxdeals.api;

import com.bloomberg.fxdeals.repository.DealRepository;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@DisplayName("Deal API Tests")
class DealApiTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("fxdeals_test")
            .withUsername("test")
            .withPassword("test");
    @LocalServerPort
    private int port;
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
        RestAssured.port = port;
        RestAssured.basePath = "/api/v1/deals";
        dealRepository.deleteAll();
    }

    private String deal(String id, String from, String to, String amount) {
        return String.format("[{\"dealUniqueId\":\"%s\",\"fromCurrencyCode\":\"%s\",\"toCurrencyCode\":\"%s\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":%s}]", id, from, to, amount);
    }

    private String validDeal(String id) {
        return deal(id, "USD", "EUR", "1000");
    }

    @Nested
    @DisplayName("Success Tests")
    class SuccessTests {

        @Test
        @DisplayName("Import single deal")
        void singleDeal() {
            given().contentType(ContentType.JSON).body(validDeal("FX-001"))
                    .when().post()
                    .then().statusCode(200)
                    .body("status", equalTo("SUCCESS"))
                    .body("successCount", equalTo(1))
                    .body("failedCount", equalTo(0));
        }

        @Test
        @DisplayName("Import multiple deals")
        void multipleDeals() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}," +
                    "{\"dealUniqueId\":\"FX-002\",\"fromCurrencyCode\":\"GBP\",\"toCurrencyCode\":\"JPY\",\"dealTimestamp\":\"2024-01-15T11:00:00\",\"dealAmount\":2000}]";

            given().contentType(ContentType.JSON).body(body)
                    .when().post()
                    .then().statusCode(200)
                    .body("status", equalTo("SUCCESS"))
                    .body("successCount", equalTo(2));
        }

        @Test
        @DisplayName("Min/max amounts accepted")
        void amountBoundaries() {
            given().contentType(ContentType.JSON).body(deal("FX-MIN", "USD", "EUR", "0.01"))
                    .when().post().then().statusCode(200);

            given().contentType(ContentType.JSON).body(deal("FX-MAX", "USD", "EUR", "999999999999.99"))
                    .when().post().then().statusCode(200);
        }
    }

    @Nested
    @DisplayName("Validation Tests")
    class ValidationTests {

        @Test
        @DisplayName("Reject null dealUniqueId")
        void nullDealId() {
            String body = "[{\"dealUniqueId\":null,\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400)
                    .body("results[0].errors", hasItem(containsString("dealUniqueId")));
        }

        @Test
        @DisplayName("Reject empty dealUniqueId")
        void emptyDealId() {
            String body = "[{\"dealUniqueId\":\"\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400);
        }

        @Test
        @DisplayName("Reject blank dealUniqueId")
        void blankDealId() {
            String body = "[{\"dealUniqueId\":\"   \",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400);
        }

        @Test
        @DisplayName("Reject lowercase currency")
        void lowercaseCurrency() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"usd\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400)
                    .body("results[0].errors", hasItem(containsString("fromCurrencyCode")));
        }

        @Test
        @DisplayName("Reject wrong length currency")
        void wrongLengthCurrency() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"US\",\"toCurrencyCode\":\"EURO\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400)
                    .body("results[0].errors", hasSize(2));
        }

        @Test
        @DisplayName("Reject null currencies")
        void nullCurrencies() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":null,\"toCurrencyCode\":null,\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400);
        }

        @Test
        @DisplayName("Reject null timestamp")
        void nullTimestamp() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":null,\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400)
                    .body("results[0].errors", hasItem(containsString("dealTimestamp")));
        }

        @Test
        @DisplayName("Reject null amount")
        void nullAmount() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":null}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400)
                    .body("results[0].errors", hasItem(containsString("dealAmount")));
        }

        @Test
        @DisplayName("Reject zero amount")
        void zeroAmount() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":0}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400)
                    .body("results[0].errors", hasItem(containsString("greater than zero")));
        }

        @Test
        @DisplayName("Reject negative amount")
        void negativeAmount() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":-100}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400);
        }

        @Test
        @DisplayName("Collect all 5 validation errors")
        void allErrors() {
            String body = "[{\"dealUniqueId\":null,\"fromCurrencyCode\":null,\"toCurrencyCode\":null,\"dealTimestamp\":null,\"dealAmount\":null}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(400)
                    .body("results[0].errors", hasSize(5));
        }
    }

    @Nested
    @DisplayName("Duplicate Prevention Tests")
    class DuplicateTests {

        @Test
        @DisplayName("Reject duplicate deal")
        void rejectDuplicate() {
            given().contentType(ContentType.JSON).body(validDeal("FX-001")).when().post().then().statusCode(200);
            given().contentType(ContentType.JSON).body(validDeal("FX-001"))
                    .when().post()
                    .then().statusCode(400)
                    .body("results[0].status", equalTo("DUPLICATE"))
                    .body("results[0].errors", hasItem(containsString("already exists")));
        }

        @Test
        @DisplayName("Reject duplicate in same batch")
        void duplicateInBatch() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}," +
                    "{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"GBP\",\"toCurrencyCode\":\"JPY\",\"dealTimestamp\":\"2024-01-15T11:00:00\",\"dealAmount\":2000}]";

            given().contentType(ContentType.JSON).body(body)
                    .when().post()
                    .then().statusCode(207)
                    .body("successCount", equalTo(1))
                    .body("failedCount", equalTo(1))
                    .body("results[1].status", equalTo("DUPLICATE"));
        }

        @Test
        @DisplayName("Trim dealUniqueId for duplicate check")
        void trimmedDuplicate() {
            given().contentType(ContentType.JSON).body(validDeal("FX-001")).when().post().then().statusCode(200);
            String body = "[{\"dealUniqueId\":\"  FX-001  \",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post()
                    .then().statusCode(400).body("results[0].status", equalTo("DUPLICATE"));
        }
    }

    @Nested
    @DisplayName("Partial Success (No Rollback) Tests")
    class PartialSuccessTests {

        @Test
        @DisplayName("Return PARTIAL when mixed results")
        void partialSuccess() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}," +
                    "{\"dealUniqueId\":\"FX-002\",\"fromCurrencyCode\":\"invalid\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}," +
                    "{\"dealUniqueId\":\"FX-003\",\"fromCurrencyCode\":\"GBP\",\"toCurrencyCode\":\"JPY\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":2000}]";

            given().contentType(ContentType.JSON).body(body)
                    .when().post()
                    .then().statusCode(207)
                    .body("status", equalTo("PARTIAL"))
                    .body("successCount", equalTo(2))
                    .body("failedCount", equalTo(1))
                    .body("results[0].status", equalTo("SUCCESS"))
                    .body("results[1].status", equalTo("FAILED"))
                    .body("results[2].status", equalTo("SUCCESS"));
        }

        @Test
        @DisplayName("Persist successful deals when others fail (no rollback)")
        void noRollback() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}," +
                    "{\"dealUniqueId\":null,\"fromCurrencyCode\":null,\"toCurrencyCode\":null,\"dealTimestamp\":null,\"dealAmount\":null}," +
                    "{\"dealUniqueId\":\"FX-003\",\"fromCurrencyCode\":\"GBP\",\"toCurrencyCode\":\"JPY\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":2000}]";

            given().contentType(ContentType.JSON).body(body).when().post().then().statusCode(207);

            Assertions.assertEquals(2, dealRepository.count());
            Assertions.assertTrue(dealRepository.existsByDealUniqueId("FX-001"));
            Assertions.assertTrue(dealRepository.existsByDealUniqueId("FX-003"));
        }

        @Test
        @DisplayName("Complex: new + duplicate + invalid")
        void complexScenario() {
            given().contentType(ContentType.JSON).body(validDeal("FX-EXISTING")).when().post().then().statusCode(200);

            String body = "[{\"dealUniqueId\":\"FX-NEW\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}," +
                    "{\"dealUniqueId\":\"FX-EXISTING\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}," +
                    "{\"dealUniqueId\":\"FX-BAD\",\"fromCurrencyCode\":\"bad\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";

            given().contentType(ContentType.JSON).body(body)
                    .when().post()
                    .then().statusCode(207)
                    .body("successCount", equalTo(1))
                    .body("failedCount", equalTo(2))
                    .body("results[0].status", equalTo("SUCCESS"))
                    .body("results[1].status", equalTo("DUPLICATE"))
                    .body("results[2].status", equalTo("FAILED"));
        }
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("Reject empty array")
        void emptyArray() {
            given().contentType(ContentType.JSON).body("[]").when().post().then().statusCode(400);
        }

        @Test
        @DisplayName("Reject invalid JSON")
        void invalidJson() {
            given().contentType(ContentType.JSON).body("invalid").when().post().then().statusCode(400);
        }

        @Test
        @DisplayName("Reject object instead of array")
        void objectInsteadOfArray() {
            given().contentType(ContentType.JSON).body("{}").when().post().then().statusCode(400);
        }

        @Test
        @DisplayName("Accept special chars in dealUniqueId")
        void specialChars() {
            String body = "[{\"dealUniqueId\":\"FX/2024-01/USD-EUR\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post().then().statusCode(200);
        }

        @Test
        @DisplayName("Handle large batch")
        void largeBatch() {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < 50; i++) {
                if (i > 0) sb.append(",");
                sb.append(String.format("{\"dealUniqueId\":\"FX-%04d\",\"fromCurrencyCode\":\"USD\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}", i));
            }
            sb.append("]");

            given().contentType(ContentType.JSON).body(sb.toString())
                    .when().post()
                    .then().statusCode(200).body("successCount", equalTo(50));
        }
    }

    @Nested
    @DisplayName("Response Format")
    class ResponseFormat {

        @Test
        @DisplayName("Success response structure")
        void successStructure() {
            given().contentType(ContentType.JSON).body(validDeal("FX-001"))
                    .when().post()
                    .then().statusCode(200)
                    .body("status", notNullValue())
                    .body("totalReceived", notNullValue())
                    .body("successCount", notNullValue())
                    .body("failedCount", notNullValue())
                    .body("results", notNullValue())
                    .body("results[0].dealUniqueId", equalTo("FX-001"))
                    .body("results[0].status", equalTo("SUCCESS"));
        }

        @Test
        @DisplayName("Error response includes errors array")
        void errorStructure() {
            String body = "[{\"dealUniqueId\":\"FX-001\",\"fromCurrencyCode\":\"bad\",\"toCurrencyCode\":\"EUR\",\"dealTimestamp\":\"2024-01-15T10:00:00\",\"dealAmount\":1000}]";
            given().contentType(ContentType.JSON).body(body)
                    .when().post()
                    .then().statusCode(400)
                    .body("results[0].errors", notNullValue())
                    .body("results[0].errors", not(empty()));
        }
    }
}
