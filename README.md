# Campus Equipment Lending (Lab 02 & Lab 03)

Spring Boot REST API for managing campus lending desk profiles (`LendingDeskProfile`) and the physical equipment units each desk owns (`EquipmentItem`).

## Project Overview

This repository extends the **Lab 02** **Campus Equipment Lending** API with **Lab 03** validation, database-level pagination, custom exceptions, and centralized error handling:
- **`LendingDeskProfile`** (`/api/profiles`) — Directory of campus lending desks with unique contact emails and supported category tags.
- **`EquipmentItem`** (`/api/listings`) — Individual physical equipment units, each belonging to an existing `LendingDeskProfile`.
- Full DTO-based CRUD (`POST`, `GET`, `PUT`, `PATCH`), case-insensitive exact tag search (`DISTINCT`), and owner-based listing lookup.
- **Lab 03 additions:**
  - Jakarta Bean Validation on request DTOs, nested tag values, path variables, and query parameters.
  - Database-level pagination (`Page` / `Pageable`) sorted by generated `id` ascending on all five collection endpoints.
  - Custom `RuntimeException` hierarchy for domain and request errors.
  - Centralized `@RestControllerAdvice` error handling returning consistent `ErrorResponse` JSON payloads.

## Technologies Used

- **Java 25**
- **Spring Boot 4.2.0**
  - `spring-boot-starter-webmvc`
  - `spring-boot-starter-data-jpa`
  - `spring-boot-starter-validation`
- **H2 Database** (file-based relational DB by default so records persist across restarts; PostgreSQL driver is also included for optional external DB configuration)
- **JUnit 5 & Spring MockMvc** for integration testing
- **Maven** for build and dependency management

## Prerequisites

- **JDK 25**
- **Maven 3.10+** (or an IDE with built-in Maven support such as IntelliJ IDEA)

## Database Setup Instructions

No external database server is required by default. The application uses a **file-based H2 relational database** created automatically at `./data/campus-equipment-lending` on first startup.

- Schema tables (`lending_desk_profiles`, `lending_desk_supported_categories`, `equipment_items`, `equipment_item_categories`) are managed automatically by Hibernate (`ddl-auto=update`).
- Email uniqueness on `lending_desk_profiles.email` is enforced at the database level (`unique = true`).
- Because H2 writes to disk (`./data/`), created profiles and listings persist across application restarts.
- `./data/` and `*.mv.db` / `*.trace.db` are excluded from Git via `.gitignore`.
- The H2 web console is enabled at `http://localhost:8080/h2-console` using the JDBC URL `jdbc:h2:file:./data/campus-equipment-lending` and username `sa` (empty password).

## Application Configuration

Configuration lives in `src/main/resources/application.properties`:

```properties
spring.application.name=Campus Equipment Lending

# File-based H2 relational database so records persist across application restarts
spring.datasource.url=jdbc:h2:file:./data/campus-equipment-lending;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=

spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false

spring.h2.console.enabled=true
server.error.include-message=always
```

No real credentials, API keys, or secrets are stored in the repository. For an external database (e.g., PostgreSQL), supply overrides via environment variables or an untracked `application-local.properties` file.

## Project Structure

Base package: `edu.sst.campusequipmentlending`

- `CampusEquipmentLendingApplication` — Spring Boot entry point
- `entity/` — `LendingDeskProfile`, `EquipmentItem`
- `repository/` — `LendingDeskProfileRepository`, `EquipmentItemRepository`
- `dto/`
  - `LendingDeskProfileCreateRequest`, `LendingDeskProfileReplaceRequest`, `LendingDeskProfilePatchRequest`, `LendingDeskProfileResponse`, `LendingDeskProfilePageResponse`
  - `EquipmentItemCreateRequest`, `EquipmentItemReplaceRequest`, `EquipmentItemPatchRequest`, `EquipmentItemResponse`, `EquipmentItemPageResponse`
  - `ErrorResponse`
- `exception/`
  - `LendingDeskProfileNotFoundException`
  - `EquipmentItemNotFoundException`
  - `DuplicateLendingDeskProfileEmailException`
  - `InvalidRequestException`
  - `GlobalExceptionHandler`
- `validation/`
  - `TrimmedSize`, `TrimmedSizeValidator` — Jakarta Bean Validation constraint that checks string length after trimming
- `service/` — `LendingDeskProfileService`, `EquipmentItemService`
- `controller/` — `LendingDeskProfileController`, `EquipmentItemController`

## Running the Application

```bash
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

## API Endpoints

### LendingDeskProfile (`/api/profiles`)

| Method | Path | Controller Method | Validation & Query Parameters | Success Status | Error Statuses |
|--------|------|-------------------|-------------------------------|----------------|----------------|
| `POST` | `/api/profiles` | `create` | `@Valid LendingDeskProfileCreateRequest` | `201 Created` | `400`, `409`, `415` |
| `GET` | `/api/profiles` | `findAll` | `page` (default `0`, min `0`), `size` (default `10`, range `1–100`) | `200 OK` (`LendingDeskProfilePageResponse`) | `400` |
| `GET` | `/api/profiles/{id}` | `findById` | Positive `id` | `200 OK` | `400`, `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | Positive `id` + `@Valid LendingDeskProfileReplaceRequest` | `200 OK` | `400`, `404`, `409`, `415` |
| `PATCH` | `/api/profiles/{id}` | `patch` | Positive `id` + `@Valid LendingDeskProfilePatchRequest` | `200 OK` | `400`, `404`, `409`, `415` |
| `GET` | `/api/profiles/search` | `searchByTag` | Required `tag` (trimmed, 1–40 chars), `page`, `size` | `200 OK` (`LendingDeskProfilePageResponse`) | `400` |

### EquipmentItem (`/api/listings`)

| Method | Path | Controller Method | Validation & Query Parameters | Success Status | Error Statuses |
|--------|------|-------------------|-------------------------------|----------------|----------------|
| `POST` | `/api/listings` | `create` | `@Valid EquipmentItemCreateRequest` | `201 Created` | `400`, `404`, `415` |
| `GET` | `/api/listings` | `findAll` | `page` (default `0`, min `0`), `size` (default `10`, range `1–100`) | `200 OK` (`EquipmentItemPageResponse`) | `400` |
| `GET` | `/api/listings/{id}` | `findById` | Positive `id` | `200 OK` | `400`, `404` |
| `PUT` | `/api/listings/{id}` | `replace` | Positive `id` + `@Valid EquipmentItemReplaceRequest` | `200 OK` | `400`, `404`, `415` |
| `PATCH` | `/api/listings/{id}` | `patch` | Positive `id` + `@Valid EquipmentItemPatchRequest` | `200 OK` | `400`, `404`, `415` |
| `GET` | `/api/listings/search` | `searchByTag` | Required `tag` (trimmed, 1–40 chars), `page`, `size` | `200 OK` (`EquipmentItemPageResponse`) | `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | Positive `ownerId`, `page`, `size` | `200 OK` (`EquipmentItemPageResponse`) | `400`, `404` |

## Validation Rules (Lab 03)

- **Desk name (`deskName`) / asset name (`assetName`)**: Required on create/replace, nonblank, 2–100 characters after trimming.
- **Contact email (`email`)**: Required on create/replace, valid email format, maximum 254 characters.
- **Equipment summary (`equipmentSummary`) / description (`description`)**: Required on create/replace, nonblank, 5–1000 characters after trimming.
- **Category tags (`supportedCategories` / `categories`)**: Required array on create/replace, 0–10 tags, each nonblank and 1–40 characters after trimming.
- **Owner ID (`ownerId`)**: Required on listing create/replace, positive integer.
- **Path IDs (`id`, `ownerId`)**: Positive integer (`>= 1`). Syntactically valid nonexistent owner ID returns `404`.
- **Search `tag`**: Required, nonblank, 1–40 characters after trimming.
- **Pagination params**: `page` defaults to `0` (minimum `0`); `size` defaults to `10` (range `1–100`).
- **PATCH semantics**:
  - Omitted fields remain unchanged.
  - Explicit `null` for any field is rejected with HTTP `400` without modifying stored data.
  - Empty array `[]` clears `supportedCategories` or `categories`.
  - Empty JSON object `{}` is a valid no-op returning `200 OK`.

## Pagination Response Format (Lab 03)

All five collection endpoints execute database-level pagination via Spring Data JPA `Page` and `Pageable`, sorted consistently by generated `id` ascending. Tag searches use `DISTINCT` with an explicit `COUNT(DISTINCT ...)` query.

Both `LendingDeskProfilePageResponse` and `EquipmentItemPageResponse` return:

```json
{
  "content": [
    {
      "id": 1,
      "deskName": "Media Lab Lending Desk",
      "email": "media-desk@example.test",
      "equipmentSummary": "Camera and audio equipment",
      "supportedCategories": ["media", "audio"]
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

- When there are no matching records: `content: []`, `totalElements: 0`, `totalPages: 0`, `first: true`, `last: true`.
- Out-of-range pages return HTTP `200 OK` with `content: []` and accurate totals.

## Custom Exceptions & Centralized Error Handling (Lab 03)

Custom exceptions in `edu.sst.campusequipmentlending.exception` (all extend `RuntimeException`):

| Exception Class | Raised When | HTTP Status |
|-----------------|-------------|-------------|
| `LendingDeskProfileNotFoundException` | Requested lending desk profile or owner ID does not exist | `404 Not Found` |
| `EquipmentItemNotFoundException` | Requested equipment item ID does not exist | `404 Not Found` |
| `DuplicateLendingDeskProfileEmailException` | Contact email already belongs to another profile (also translated from DB unique constraint violations) | `409 Conflict` |
| `InvalidRequestException` | Service detects invalid data or values | `400 Bad Request` |

`GlobalExceptionHandler` (`@RestControllerAdvice`) returns `ErrorResponse` for all errors:

| Handler Method | Handles | HTTP Status |
|----------------|---------|-------------|
| `handleLendingDeskProfileNotFound` | `LendingDeskProfileNotFoundException` | `404` |
| `handleEquipmentItemNotFound` | `EquipmentItemNotFoundException` | `404` |
| `handleDuplicateLendingDeskProfileEmail` | `DuplicateLendingDeskProfileEmailException` | `409` |
| `handleInvalidRequest` | `InvalidRequestException` | `400` |
| `handleBodyValidation` | `MethodArgumentNotValidException` | `400` |
| `handleParameterValidation` | `ConstraintViolationException`, `HandlerMethodValidationException` | `400` |
| `handleMalformedRequest` | `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException` | `400` |
| `handleMethodNotSupported` | `HttpRequestMethodNotSupportedException` | `405` |
| `handleMediaTypeNotSupported` | `HttpMediaTypeNotSupportedException` | `415` |
| `handleNoResourceFound` | `NoResourceFoundException` | `404` |
| `catchAll` | `Exception` | `500` |

### Example `ErrorResponse` Payloads

**Validation error (`400 Bad Request`):**
```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {
    "deskName": "deskName must be between 2 and 100 characters",
    "email": "email must be a valid email address"
  }
}
```

**Unexpected server error (`500 Internal Server Error`):**
```json
{
  "status": 500,
  "message": "Internal server error",
  "path": "/api/profiles",
  "errors": {}
}
```
The actual exception stack trace is logged server-side and never exposed to API clients.

## Example Requests (`curl`)

**1. Create a lending desk profile (`201 Created`)**
```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "deskName": "Media Lab Lending Desk",
    "email": "media-desk@example.test",
    "equipmentSummary": "Camera and audio equipment",
    "supportedCategories": ["media", "audio"]
  }'
```

**2. Create an equipment listing under that profile (`201 Created`)**
```bash
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "assetName": "Camera CAM-014",
    "description": "Mirrorless camera kit with battery and bag",
    "categories": ["camera"],
    "ownerId": 1
  }'
```

**3. Paginated list (`200 OK`)**
```bash
curl "http://localhost:8080/api/profiles?page=0&size=10"
curl "http://localhost:8080/api/listings?page=0&size=10"
```

**4. Paginated search by tag — case-insensitive, complete tag match (`200 OK`)**
```bash
curl "http://localhost:8080/api/profiles/search?tag=MeDiA&page=0&size=10"
curl "http://localhost:8080/api/listings/search?tag=CAMERA&page=0&size=10"
```

**5. Retrieve paginated listings by owner (`200 OK`)**
```bash
curl "http://localhost:8080/api/listings/by-owner/1?page=0&size=10"
```

**6. Empty PATCH no-op & clearing tags (`200 OK`)**
```bash
curl -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{}'

curl -X PATCH http://localhost:8080/api/listings/1 \
  -H "Content-Type: application/json" \
  -d '{ "categories": [] }'
```

Import [`postman_collection.json`](postman_collection.json) into Postman for ready-to-run requests covering all endpoints, pagination, PATCH edge cases, and error scenarios.

## Running Tests

```bash
mvn test
```

Tests run against an in-memory H2 database configured in `src/test/resources/application.properties` (except the restart-persistence test, which uses an isolated temporary file-based H2 database).

## Verification Results

All automated integration tests in `CampusEquipmentLendingApplicationTests` pass (`mvn clean verify` → `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`):

- **`sampleWalkthroughAndCrudFlow`**: Lab 02 CRUD flow updated for paginated collection responses, mixed-case exact tag search (`MeDiA`, `CAMERA`), partial tag non-match (`med` → empty page with `totalPages=0`, `first=true`, `last=true`), and owner lookup.
- **`putReplacesFullStateAndPatchEdgeCases`**: `PUT` full replacement, empty `{}` PATCH no-op, explicit `null` rejection with `400` leaving stored data unchanged, partial updates, and clearing tags with `[]`.
- **`validationRulesOnCreateReplaceAndPatch`**: Field-level rules for lengths, email format/max 254, 0–10 tags, tag length 1–40, positive `ownerId`, trimmed-length validation, and `400` error maps.
- **`paginationOnAllFiveRoutesIncludingEmptyAndOutOfRange`**: All five paginated routes, empty results, out-of-range pages returning `200` with accurate totals, `first`/`last` flags, and `DISTINCT` tag counts.
- **`errorHandlingForIdsPagingMalformedRequestsNotFoundDuplicateAndFrameworkStatuses`**: Invalid IDs, invalid `page`/`size`, missing/blank/oversized `tag`, malformed JSON, duplicate email on `POST`/`PUT`/`PATCH` (`409`), missing resources (`404`), unknown owner ID (`404`), and framework statuses `405` and `415`.
- **`catchAllReturnsSafe500WithoutLeakingInternalDetails`**: Simulated unexpected exception returning HTTP `500`, `message: "Internal server error"`, and `errors: {}` without leaking internal details.
- **`recordsSurviveApplicationRestart`**: File-based H2 persistence across Spring Boot application restarts.
