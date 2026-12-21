# Campus Equipment Lending (Lab 02)

Spring Boot REST API for managing campus lending desk profiles (`LendingDeskProfile`) and the physical equipment units each desk owns (`EquipmentItem`).

## Project Overview

This repository implements the **Lab 02** scope of **Campus Equipment Lending**:
- **`LendingDeskProfile`** (`/api/profiles`) — Directory of campus lending desks with unique contact emails and supported category tags.
- **`EquipmentItem`** (`/api/listings`) — Individual physical equipment units, each belonging to an existing `LendingDeskProfile`.
- Full DTO-based CRUD (`POST`, `GET`, `PUT`, `PATCH`), case-insensitive exact tag search (`DISTINCT`), and owner-based listing lookup.
- Out-of-scope items for Lab 02 (loan requests, availability by date, staff decisions, pickups/returns, authentication, pagination, and global exception handlers) are intentionally excluded.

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
- `dto/` — `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` records for both modules
- `service/` — `LendingDeskProfileService`, `EquipmentItemService`
- `controller/` — `LendingDeskProfileController`, `EquipmentItemController`

## Running the Application

```bash
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

## API Endpoints & Examples

### LendingDeskProfile (`/api/profiles`)

| Method | Path | Controller Method | Success Status | Error Statuses |
|--------|------|-------------------|----------------|----------------|
| `POST` | `/api/profiles` | `create` | `201 Created` | `400`, `409` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` | — |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` | `404` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` | `400`, `404`, `409` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` | `400`, `404`, `409` |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | `200 OK` | `400` |

### EquipmentItem (`/api/listings`)

| Method | Path | Controller Method | Success Status | Error Statuses |
|--------|------|-------------------|----------------|----------------|
| `POST` | `/api/listings` | `create` | `201 Created` | `400`, `404` |
| `GET` | `/api/listings` | `findAll` | `200 OK` | — |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` | `404` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` | `400`, `404` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` | `400`, `404` |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | `200 OK` | `400` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` | `404` |

### Example Requests (`curl`)

**1. Create a lending desk profile (`201 Created`)**
```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "deskName": "Media Lab Lending Desk",
    "email": "media-desk@example.test",
    "equipmentSummary": "Camera and audio equipment",
    "supportedCategories": ["media"]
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

**3. Replace a profile (`PUT`, `200 OK`)**
```bash
curl -X PUT http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "deskName": "Media Lab Lending Desk (Main)",
    "email": "media-desk@example.test",
    "equipmentSummary": "Cameras, microphones, and lighting kits",
    "supportedCategories": ["media", "camera", "audio"]
  }'
```

**4. Partially update a listing (`PATCH`, `200 OK`)**
```bash
curl -X PATCH http://localhost:8080/api/listings/1 \
  -H "Content-Type: application/json" \
  -d '{
    "assetName": null,
    "description": "Mirrorless camera kit with battery, charger, and bag"
  }'
```

**5. Search by tag — case-insensitive, complete tag match (`200 OK`)**
```bash
curl "http://localhost:8080/api/profiles/search?tag=MeDiA"
curl "http://localhost:8080/api/listings/search?tag=CAMERA"
```

**6. Retrieve listings by owner (`200 OK`)**
```bash
curl http://localhost:8080/api/listings/by-owner/1
```

Import [`postman_collection.json`](postman_collection.json) into Postman for ready-to-run requests covering all endpoints and error scenarios.

## DTO Design Decisions

- Separate Java `record` DTOs live in `edu.sst.campusequipmentlending.dto`:
  - `LendingDeskProfileCreateRequest`, `LendingDeskProfileReplaceRequest`, `LendingDeskProfilePatchRequest`, `LendingDeskProfileResponse`
  - `EquipmentItemCreateRequest`, `EquipmentItemReplaceRequest`, `EquipmentItemPatchRequest`, `EquipmentItemResponse`
- JPA entities remain strictly inside the persistence and service layers; controllers accept request DTOs and return response DTOs.
- Generated IDs are preserved on updates and are never accepted in request DTOs.
- **`PUT` (`ReplaceRequest`)**: Supplies the complete editable state for the resource.
- **`PATCH` (`PatchRequest`)**: Supports partial updates. Both **omitted fields** and **explicit `null` values** preserve the existing persisted value. Non-null fields are trimmed and validated before saving.

## Validation & Error-Handling Behaviour

- **Bean Validation (`@Valid`)** enforces required/non-blank strings, valid email format, non-empty category lists, and required `ownerId` on create/replace requests.
- **Service-level checks** throw Spring `ResponseStatusException` with the required HTTP status codes (without a global exception handler, matching Lab 02 scope):
  - **`400 Bad Request`**: Invalid request payloads, missing or blank `tag` query parameter, or blank strings / empty category lists in `PATCH`.
  - **`404 Not Found`**: Missing profile ID, missing listing ID, nonexistent `ownerId` when creating/updating a listing, or nonexistent `ownerId` in `/api/listings/by-owner/{ownerId}`.
  - **`409 Conflict`**: Duplicate contact email (case-insensitive) when creating or updating a `LendingDeskProfile`. Updating a profile with its own email (even in different casing) is allowed.
- **Empty results**: Lists and searches with no matches return `200 OK` with an empty JSON array `[]`.

## Running Tests

```bash
mvn test
```

Tests run against an in-memory H2 database configured in `src/test/resources/application.properties` (except the restart-persistence test, which uses an isolated temporary file-based H2 database).

## Verification Results

All automated integration tests in `CampusEquipmentLendingApplicationTests` pass (`Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`):

- **`sampleWalkthroughAndCrudFlow`**: Created `Media Lab Lending Desk` (`media-desk@example.test`) and `Camera CAM-014` under that owner; verified list, retrieve by ID, DTO response fields, mixed-case exact tag search (`MeDiA`, `CAMERA`), partial tag non-match (`med` → `[]`), and owner lookup (`/api/listings/by-owner/{ownerId}`).
- **`putReplacesFullStateAndPatchPreservesOmittedOrNullFields`**: Verified `PUT` replaces the full editable state while preserving generated IDs, and `PATCH` updates only supplied fields while preserving omitted and explicit `null` fields.
- **`errorStatusesForInvalidInputMissingRecordAndDuplicateEmail`**: Verified `400` on invalid profile/listing inputs, `404` on missing profile/listing/owner lookups and updates, `409` on case-insensitive duplicate email creation, and `200` with `[]` for an existing owner with no listings.
- **`edgeCasesDistinctTagsDuplicateEmailOnUpdateAndEmptyResults`**: Verified `[]` on empty collections, `DISTINCT` tag search for case-variant tags (`"media"`, `"Media"` / `"camera"`, `"CAMERA"`), `400` on blank/missing `tag` and blank/empty `PATCH` fields, `409` on duplicate email during `PUT`/`PATCH`, `200` when updating a profile with its own email, `404` on unknown `ownerId` during `PATCH`, and `200` when reassigning a listing to another existing owner.
- **`recordsSurviveApplicationRestart`**: Verified records persisted to a file-based H2 database survive closing and restarting the Spring Boot application context against the same database file.
