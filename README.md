# Campus Equipment Lending

Spring Boot Lab 02: a directory of campus lending desks and the individual equipment units each desk manages. One listing is one physical unit and belongs to one desk.

Built with Java 21, Spring Boot 4.2.1, Spring Data JPA, and PostgreSQL. Loan requests, authentication, pagination, and a global error handler are outside this lab.

## Setup

You need JDK 21 and a running PostgreSQL server. The Maven wrapper is included.

```bash
createdb campus_equipment_lending
./mvnw spring-boot:run
```

The API starts on `http://localhost:8080`. Tables are created on first start and kept on later starts (`ddl-auto=update`).

By default the app connects to `localhost:5432` as your operating system user with no password, which matches a Homebrew PostgreSQL install. Override it with environment variables:

| Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/campus_equipment_lending` |
| `DB_USERNAME` | your OS username |
| `DB_PASSWORD` | empty |

```bash
DB_USERNAME=postgres DB_PASSWORD=secret ./mvnw spring-boot:run
```

Run the tests with `./mvnw test`. They use in-memory H2, so they need no database.

## Endpoints

| Method | Path | Success | Errors |
| --- | --- | --- | --- |
| POST | `/api/profiles` | 201 | 400, 409 |
| GET | `/api/profiles` | 200 | |
| GET | `/api/profiles/{id}` | 200 | 400, 404 |
| PUT | `/api/profiles/{id}` | 200 | 400, 404, 409 |
| PATCH | `/api/profiles/{id}` | 200 | 400, 404, 409 |
| GET | `/api/profiles/search?tag=media` | 200 | 400 |
| POST | `/api/listings` | 201 | 400, 404 (owner) |
| GET | `/api/listings` | 200 | |
| GET | `/api/listings/{id}` | 200 | 400, 404 |
| PUT | `/api/listings/{id}` | 200 | 400, 404 (listing or owner) |
| PATCH | `/api/listings/{id}` | 200 | 400, 404 (listing or owner) |
| GET | `/api/listings/search?tag=camera` | 200 | 400 |
| GET | `/api/listings/by-owner/{ownerId}` | 200 | 400, 404 (owner) |

Lists and searches with no matches return `[]`.

### Sample walkthrough

On an empty database both records get ID 1. Otherwise use the IDs returned by the POST requests.

```bash
curl -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' -d '{
  "deskName": "Media Lab Lending Desk",
  "email": "media-desk@example.test",
  "equipmentSummary": "Camera and audio equipment",
  "supportedCategories": ["media"]
}'

curl -X POST localhost:8080/api/listings -H 'Content-Type: application/json' -d '{
  "assetName": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and bag",
  "categories": ["camera"],
  "ownerId": 1
}'

curl 'localhost:8080/api/profiles/search?tag=MEDIA'
curl 'localhost:8080/api/listings/search?tag=Camera'
curl localhost:8080/api/listings/by-owner/1

curl -X PATCH localhost:8080/api/listings/1 -H 'Content-Type: application/json' \
  -d '{"description": "Camera body only"}'
```

A listing response:

```json
{
  "id": 1,
  "assetName": "Camera CAM-014",
  "description": "Mirrorless camera kit with battery and bag",
  "categories": ["camera"],
  "ownerId": 1
}
```

## DTO and design decisions

- **Separate DTOs.** Each resource has create, replace, patch, and response records. Request DTOs have no `id`, so an `id` sent in a body is ignored and generated IDs never change.
- **PUT** needs the full editable state. A missing field returns 400. For a listing this includes `ownerId`, so PUT can move a unit to another desk.
- **PATCH** changes only the supplied fields. **An explicit `null` is treated the same as an omitted field and leaves the value unchanged.** Every field is required on the stored record, so there is nothing a `null` could validly clear. A supplied blank string or empty category list returns 400.
- **Owner as an ID.** Listings accept and return `ownerId`. The entity holds a JPA `@ManyToOne` relationship backed by a foreign key.
- **Categories** are trimmed, lower-cased, and de-duplicated when saved, and returned in alphabetical order. Search matches the complete tag in any letter case, so `cam` does not match `camera`. A blank or missing `tag` returns 400.
- **Contact emails** are stored in lower case and are unique regardless of letter case. The service checks first, and a database unique constraint covers simultaneous requests. Both cases return 409.
- **Errors** use `ResponseStatusException` and Spring Boot's default error body, with messages enabled.

## Verification results

Last run on 18 December 2026 with PostgreSQL 16 and Java 21.

| Check | Result |
| --- | --- |
| `./mvnw verify` | 26 tests, 0 failures |
| Postman collection against PostgreSQL | 29 requests, 52 assertions, 0 failures |
| Records survive a restart | Profile and listing responses identical before and after |
| 20 simultaneous creates with the same email | One 201, nineteen 409 |

The automated tests and the collection cover create, list, retrieve, replace, patch, mixed-case search, empty results, invalid input, missing records, duplicate emails, and known and unknown owners.

To repeat the API checks, start the app and import [the collection](postman/campus-equipment-lending.postman_collection.json) into Postman, then run its folders in order. From the command line:

```bash
npx newman run postman/campus-equipment-lending.postman_collection.json
```

To check persistence, create a record, stop the app, start it again, and fetch the record.
