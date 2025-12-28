# FX Deals Data Warehouse

A Spring Boot application for importing and persisting FX deal data into MySQL database.

## Features

- Accept FX deal details via REST API
- Validate deal structure (required fields, currency format, amount validation)
- Prevent duplicate deal imports
- No rollback - each valid deal is saved independently
- Partial success support (some deals can succeed while others fail)

## Tech Stack

- Java 17
- Spring Boot 3.2
- MySQL 8.0
- Docker & Docker Compose
- JaCoCo for code coverage
- Testcontainers for integration tests
- RestAssured for API tests
- K6 for performance testing

## Quick Start

### Prerequisites

- Java 17+
- Docker & Docker Compose
- Maven (or use included wrapper)

### Run with Docker

```bash
make up
docker-compose up --build -d
```

This starts MySQL and the application. API available at `http://localhost:8080`.

### Run Tests

```bash
make test
```

### Run Tests with Coverage Report

```bash
make coverage
```

View coverage report: `target/site/jacoco/index.html`

### Stop Services

```bash
make down
docker-compose down -v
```

## API Endpoint

### Import Deals

**POST** `/api/v1/deals`

**Request Body:**

```json
[
  {
    "dealUniqueId": "FX-001",
    "fromCurrencyCode": "USD",
    "toCurrencyCode": "EUR",
    "dealTimestamp": "2024-01-15T10:30:00",
    "dealAmount": 1000000.50
  }
]
```

**Response Codes:**

- `200 OK` - All deals imported successfully
- `207 Multi-Status` - Some deals succeeded, some failed (partial success)
- `400 Bad Request` - All deals failed validation

## Validation Rules

| Field            | Rule                                      |
|------------------|-------------------------------------------|
| dealUniqueId     | Required, non-empty, trimmed              |
| fromCurrencyCode | Required, 3 uppercase letters (e.g., USD) |
| toCurrencyCode   | Required, 3 uppercase letters (e.g., EUR) |
| dealTimestamp    | Required, ISO datetime format             |
| dealAmount       | Required, must be greater than zero       |

---

## Testing

### Coverage Target

**100% line coverage** for production code related to:

- Controller layer
- Validation (DealValidator using Bean Validation)
- Deduplication (service layer duplicate check)
- Import flow (DealServiceImpl)

Build fails if coverage target is not met: `./mvnw verify`

### JaCoCo Exclusions (Justification)

| Excluded Class        | Reason                                                        |
|-----------------------|---------------------------------------------------------------|
| `FxDealsApplication`  | Bootstrap class with only `main()` method                     |
| `model/dto/*`         | Simple POJOs - only Lombok-generated getters/setters/builders |
| `model/entity/Deal`   | Simple JPA entity - only Lombok-generated code                |
| `model/enums/*`       | Simple enums with no business logic                           |

### Test Structure

| Type                  | Location                         | Description                                            |
|-----------------------|----------------------------------|--------------------------------------------------------|
| **Unit Tests**        | `src/test/java/.../unit/`        | Tests business logic with mocked dependencies          |
| **Integration Tests** | `src/test/java/.../integration/` | Tests DB operations with real MySQL via Testcontainers |
| **API Tests**         | `src/test/java/.../api/`         | RestAssured tests against full stack with real DB      |

### Unit Tests

Test classes in `src/test/java/.../unit/`:

| Class                        | Coverage                                                          |
|------------------------------|-------------------------------------------------------------------|
| `DealServiceImplTest`        | Service layer: import, validation, deduplication, error handling  |
| `DealControllerTest`         | Controller: HTTP status codes, response structure                 |
| `DealValidatorTest`          | All validation rules via Bean Validation, negative/boundary cases |
| `ValidationResultTest`       | ValidationResult utility class                                    |
| `GlobalExceptionHandlerTest` | Exception handling                                                |

### Integration Tests

`DealIntegrationTest` - Tests with real MySQL database:

- Deal persistence
- Duplicate prevention at DB level
- Partial success (no rollback)
- Data integrity (precision, timestamps)

### API Tests (RestAssured)

`DealApiTest` - 27 comprehensive REST API tests with real MySQL via Testcontainers:

**Success Tests (3)**
- `singleDeal` - Single deal import → 200 OK, status=SUCCESS
- `multipleDeals` - 2 deals → 200 OK, successCount=2
- `amountBoundaries` - 0.01 and 999999999999.99 accepted

**Validation Tests (11)**
- `nullDealId` - null ID → 400, error contains "dealUniqueId"
- `emptyDealId` - "" → 400
- `blankDealId` - "   " → 400
- `lowercaseCurrency` - "usd" → 400
- `wrongLengthCurrency` - "US"/"EURO" → 400, 2 errors
- `nullCurrencies` - null from/to → 400
- `nullTimestamp` - null → 400
- `nullAmount` - null → 400
- `zeroAmount` - 0 → 400, "greater than zero"
- `negativeAmount` - -100 → 400
- `allErrors` - all null → 400, exactly 5 errors

**Duplicate Prevention Tests (3)**
- `rejectDuplicate` - Same ID twice → 400, DUPLICATE status
- `duplicateInBatch` - Dup in batch → 207, 1 success + 1 fail
- `trimmedDuplicate` - "  FX-001  " = "FX-001" → DUPLICATE

**Partial Success / No Rollback Tests (3)**
- `partialSuccess` - Valid+invalid+valid → 207, 2 success + 1 fail
- `noRollback` - DB verified: 2 deals saved despite 1 failure
- `complexScenario` - new+dup+invalid → 207, proper statuses

**Edge Cases (5)**
- `emptyArray` - [] → 400
- `invalidJson` - "invalid" → 400
- `objectInsteadOfArray` - {} → 400
- `specialChars` - "FX/2024-01/USD-EUR" → 200
- `largeBatch` - 50 deals → 200, successCount=50

**Response Format (2)**
- `successStructure` - All fields present
- `errorStructure` - errors array populated

### Requirements to Tests Mapping

| Requirement                       | Test Classes                                                                                                               |
|-----------------------------------|----------------------------------------------------------------------------------------------------------------------------|
| **Accept deal fields**            | `DealApiTest.SuccessfulImportTests` - validates all 5 fields accepted                                                      |
| **Validate row structure**        | `DealValidatorTest` (unit), `DealApiTest.ValidationFailureTests` (API)                                                     |
| **Prevent duplicate imports**     | `DealServiceImplTest.DeduplicationTests`, `DealApiTest.DuplicatePreventionTests`, `DealIntegrationTest.DeduplicationTests` |
| **No rollback (partial success)** | `DealServiceImplTest.ErrorHandlingTests`, `DealApiTest.PartialSuccessTests`, `DealIntegrationTest.PartialSuccessTests`     |

### Commands

```bash
# Run all tests
make test
# or
./mvnw test

# Run tests with coverage check (fails if < 100%)
make coverage
# or
./mvnw verify

# View coverage report
open target/site/jacoco/index.html
```

### Reproducibility

All tests run from a clean checkout:

```bash
git clone <repo>
cd fx-deals
make test      # Run all tests
make coverage  # Run with coverage report
```

No manual steps required. Tests use Testcontainers (Docker) for real MySQL.

---

## Commands

```bash
make help      # Show all commands
make build     # Build the application
make test      # Run all tests
make coverage  # Run tests with coverage (build fails if < 100%)
make up        # Start with Docker Compose
make down      # Stop services
make logs      # View logs
make k6        # Run performance tests
make clean     # Clean everything
```

## Performance Testing (K6)

```bash
make k6
```
or 
```bash
make k6-full
```

Requires K6: https://k6.io/docs/getting-started/installation/

## Postman Collection

Import `postman/fx-deals-collection.json` into Postman.

Contains 12 test cases with assertions:

- Import: Single, Multiple, Duplicate, Partial Success
- Validation: Missing ID, Invalid Currency, Negative Amount, All Missing, Empty
- Edge: Large Amount, Min Amount, Special Chars, Trimmed ID
