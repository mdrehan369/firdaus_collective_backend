# AGENTS.md

## Stack & layout
- Java 17, Spring Boot 3.4.0, Maven wrapper (Maven 3.10), PostgreSQL + Spring Data JPA.
- Tests use H2 in PostgreSQL compatibility mode; see `src/test/resources/application-test.properties`.
- Base package `com.firdauscollective.backend`.
- Layers: `models` (JPA entities named `*Model`), `repositories`, `services`, `mappers` (MapStruct), `dtos/<feature>` (Java records), `controllers/admin|client`, `core` (config + exception handling), `utils`.
- No Flyway/Liquibase: schema is derived from entities via `spring.jpa.hibernate.ddl-auto=update`.
- OpenAPI docs are provided by springdoc; UI at `/swagger-ui/index.html`, JSON at `/v3/api-docs`.

## Commands
- Compile/package: `./mvnw -DskipTests package`
- Run: `./mvnw spring-boot:run`
- All tests: `./mvnw test`
- Single test class: `./mvnw -Dtest=CategoryApiIntegrationTest test`
- Multiple test classes: `./mvnw -Dtest=CategoryServiceTest,PaginationRequestTest test`
- No lint, format, or CI config exists; compiling and running tests is the only verification.

## Testing
- Tests run against an in-memory H2 database (`MODE=PostgreSQL`, `DATABASE_TO_LOWER=TRUE`) configured by the `test` profile; no local PostgreSQL is needed for tests.
- `BackendApplicationTests`, `CategoryApiIntegrationTest`, `AssetApiIntegrationTest`, and `PaginationRequestTest` live under `src/test/java`; integration tests use `@SpringBootTest`, `@AutoConfigureMockMvc`, and `@Transactional` so each test rolls back.
- `CategoryApiIntegrationTest` covers all category/subcategory routes, validation, pagination, search, sorting, 404s, and 409s.
- `AssetApiIntegrationTest` uses `@MockitoBean` for `ImageKitHelper` so uploads never call ImageKit; it covers successful fileId return and error mapping.
- `CategoryServiceTest` and `AssetServiceTest` are Mockito unit tests; `ImageKitHelperTest` mocks the SDK client and verifies exception translation.
- `PaginationRequestTest` covers defaults, clamping, and the allowed-sort fallback.
- `ModelValidationTest` uses `jakarta.validation.Validator` to verify entity-level constraints without starting Spring.
- If you add a new controller, add an integration test using the full prefixed route (e.g. `/api/v1/admin/categories`), not the unprefixed controller mapping.

## Local prerequisites / gotchas
- `application.properties` expects PostgreSQL at `localhost:5432/firdaus_collective_db`, user `postgres`, password `pass1234` for normal app runs.
- Tests use the `test` profile and H2, so `BackendApplicationTests` no longer needs a real database. Running the app without a profile still needs PostgreSQL.
- ImageKit uploads require `IMAGEKIT_PRIVATE_KEY` in the environment; `ImageKitConfig` fails fast when it is missing. Do not set `IMAGE_KIT_BASE_URL` to the CDN URL endpoint (`https://ik.imagekit.io/...`); the SDK needs its default upload host.
- `HELP.md` is generated and gitignored; it is not project documentation.

## API conventions
- Controllers declare only the resource path (e.g. `/categories`). `core/WebConfig` auto-prefixes `controllers.admin` with `/api/v1/admin` and `controllers.client` with `/api/v1`; put new controllers in the correct package instead of hardcoding prefixes.
- Controllers return `utils.ApiResponse<T>` (extends `ResponseEntity`); payload shape is `{success, message, data, errors}`.
- Throw `ResourceNotFoundException`, `ResourceAlreadyExistsException`, `BadRequestException`, or `AssetUploadException`; `core/GlobalExceptionHandler` maps them to `ProblemDetail`.
- `AssetUploadException` carries its `HttpStatus`. Map ImageKit `401/403` to `502`, `429` to `503`, file rejection to `400`, and upstream failures to `502`/`503`; log details server-side only.
- Paging uses `PaginationRequest` (1-indexed `page`, default `limit` 10, max 100) and `PagedResponse`; services convert to a `Pageable` with an allowed-sort set.
- Services normalize names with `trim().toLowerCase()` and check `existsByName...` before saving.
- DTOs are records with `jakarta.validation` annotations; controllers use `@Valid`.

## Swagger / OpenAPI
- `core/OpenApiConfig` supplies the API title/version; keep controller annotations in sync with routes.
- Add `@Tag` on controllers, `@Operation` on each endpoint, `@Parameter` on path/query params, and `@ParameterObject` on `PaginationRequest` parameters so paging fields expand.
- Add `@Schema` descriptions/examples to DTO record components and `utils.ApiResponse.Payload`.
- Do not import `io.swagger...responses.ApiResponse` in controllers that also use `utils.ApiResponse`; use the fully-qualified annotation, e.g. `@io.swagger.v3.oas.annotations.responses.ApiResponse(...)`.
- Springdoc unwraps the custom `ResponseEntity` subclass, so success responses render the `Payload<T>` envelope automatically; do not override success content with the bare DTO.
- Document error responses with `@Content(schema = @Schema(implementation = ApiResponse.Payload.class))`; otherwise Springdoc reuses the success response schema. Use `content = @Content` for `204` responses.
- Admin endpoints appear in the docs as `/api/v1/admin/...` because of `WebConfig`.

## Code conventions
- Entities use Lombok `@Getter` + `@NoArgsConstructor` plus explicit setters (no `@Data`/`@Setter`); IDs are primitive `int` for category entities and `Long` for product-related entities.
- Entities carry `jakarta.validation` constraints for required fields and numeric ranges; DB-level `nullable`, `length`, `unique`, and check constraints mirror the same invariants.
- Main code uses constructor injection only; no `@Autowired` or field injection. Tests may use `@Autowired` fields with `@SpringBootTest`.
- MapStruct mappers use `componentModel = "spring"`; generated `*MapperImpl` lives in `target/generated-sources/annotations` and must not be edited.

## Known rough edges (do not copy blindly)
- `ApiResponse` still writes a `{"success":true,"message":"Deleted!"}` body for `204 No Content` responses; tests assert only the status.
