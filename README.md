
# SportHub Booking API

[![Maven CI](https://github.com/Wytse-Maker/sporthub-booking-api/actions/workflows/maven-ci.yml/badge.svg)](https://github.com/Wytse-Maker/sporthub-booking-api/actions/workflows/maven-ci.yml)

SportHub Booking API is a Java and Spring Boot backend portfolio project for discovering basketball events, checking ticket availability and managing reservations.

The API follows hexagonal architecture and uses PostgreSQL for persistence. It also serves as the backend for [SportHub Mobile](https://github.com/Wytse-Maker/sporthub-mobile), a cross-platform React Native and Expo application developed for the Cross-Platform Development course at VIVES University of Applied Sciences.

The project is an educational demonstration. Its event data is fictional and does not represent an official NBA schedule.

## Features

- Paginated sport event listings and individual event details.
- Filtering by team name and venue city.
- Case-insensitive partial-match search across home teams, away teams, venue names and venue cities.
- Venue details and related-resource navigation using IDs.
- Ticket availability based on active bookings.
- Booking creation, retrieval by ID or user, and cancellation.
- Business-rule validation and structured API error responses.
- Swagger UI and OpenAPI documentation.
- Unit, persistence integration and web controller tests.
- Maven-based GitHub Actions continuous integration.
- Docker Compose setup with automatic demonstration data.
- Centralized CORS and environment-based database configuration.

## Quick Start with Docker (Recommended)

### Prerequisites

- Git.
- Docker Desktop or Docker Engine with Docker Compose.
- Internet access for the initial image and dependency downloads.
- Local ports 8080 and 5433 available.

No separate Java, Maven or PostgreSQL installation is needed for this Docker-based setup.

### 1. Clone the repository

```bash
git clone https://github.com/Wytse-Maker/sporthub-booking-api.git
cd sporthub-booking-api
```

### 2. Build and start the services

Ensure Docker is running, then execute:

```bash
docker compose up --build -d
```

Docker builds the Spring Boot application image using Java 25 and the Maven Wrapper, starts PostgreSQL 17 and waits for its health check before starting the application.

### 3. Verify startup

```bash
docker compose ps
docker compose logs --tail=80 app
```

| Container | Expected status | Published address |
| --- | --- | --- |
| `sporthub-postgres` | Running (healthy) | `127.0.0.1:5433` |
| `sporthub-booking-api` | Running | `127.0.0.1:8080` |

Wait for Spring Boot to finish starting before requesting data.

```bash
curl -i http://localhost:8080/api/sport-events
```

On Windows PowerShell, use `curl.exe` instead of `curl`.

The endpoint should return HTTP 200 and a paginated JSON response. A fresh database contains three demonstration events.

### 4. Explore the API

| Resource | URL |
| --- | --- |
| API base URL | http://localhost:8080 |
| Sport events | http://localhost:8080/api/sport-events |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

If necessary, Swagger UI can also be opened at `/swagger-ui/index.html`.

### 5. Stop or restart the services

```bash
docker compose down
```

This removes the containers and network while preserving the database volume.

Restart an existing setup:

```bash
docker compose up -d
```

After changing backend source code or the Dockerfile, rebuild with `docker compose up --build -d`.

Do not use `docker compose down -v` unless you deliberately want to delete the database volume and its stored data.

## Demonstration Data

`DataSeeder` initializes sample records when the sport event table is empty. On a fresh database, it creates one demo user, four basketball teams, two venues and three events.

| User property | Value |
| --- | --- |
| ID | 1 |
| First name | Demo |
| Last name | User |
| Email | demo@example.com |

The demo user ID was verified on a newly initialized Docker database. SportHub Mobile uses this ID without authentication.

| Event | Date relative to first initialization | Ticket price |
| --- | --- | --- |
| Los Angeles Lakers vs Golden State Warriors | +14 days | EUR 89.99 |
| Golden State Warriors vs Chicago Bulls | +21 days | EUR 74.99 |
| Los Angeles Lakers vs Boston Celtics | -30 days | EUR 99.99 |

The named Docker volume `sporthub_demo_postgres_data` stores the demonstration database. Existing records are preserved between restarts. The seeder does not overwrite existing events, so future events may become past events over time.

Verify the demo user with a read-only query:

```bash
docker compose exec postgres psql -U postgres -d sporthub_booking_db -c "SELECT id, first_name, last_name, email FROM users;"
```

## API Reference

| Method | Endpoint | Purpose |
| --- | --- | --- |
| GET | `/api/sport-events` | List, search and filter sport events |
| GET | `/api/sport-events/{sportEventId}` | Retrieve a sport event |
| GET | `/api/sport-events/{sportEventId}/availability` | Retrieve ticket availability |
| GET | `/api/venues/{venueId}` | Retrieve venue details |
| POST | `/api/bookings` | Create a booking |
| GET | `/api/bookings/{bookingId}` | Retrieve a booking |
| GET | `/api/bookings/users/{userId}` | Retrieve a user's bookings |
| PATCH | `/api/bookings/{bookingId}/cancel` | Cancel a booking |

For request and response schemas, use Swagger UI. Additional example requests are available in [`src/test/http/sporthub-api.http`](src/test/http/sporthub-api.http).

### Pagination, filtering and search

The sport event listing supports the query parameters `page`, `size`, `team`, `city` and `search`.

```http
GET /api/sport-events?page=0&size=2
GET /api/sport-events?team=Lakers
GET /api/sport-events?city=San%20Francisco
GET /api/sport-events?search=crypto
GET /api/sport-events?page=0&size=5&team=Warriors&city=San%20Francisco
```

Paginated responses contain `content`, `page`, `size`, `totalElements`, `totalPages` and `last`.

Sport event responses also include home and away team IDs and names, venue ID and name, start time, ticket price and capacity. These related-resource IDs allow clients to retrieve additional information without relying on names.

### Create a booking

```http
POST /api/bookings
Content-Type: application/json

{
  "userId": 1,
  "sportEventId": 1,
  "numberOfTickets": 2
}
```

Use an existing upcoming event with sufficient availability. The example uses the IDs from a fresh demonstration database.

### Cancel a booking

```http
PATCH /api/bookings/{bookingId}/cancel
```

Cancellation is subject to the 24-hour business rule.

## Business Rules and Validation

- Bookings cannot be created for events in the past.
- The number of tickets must be between 1 and 4 per booking.
- A booking cannot exceed the available event capacity.
- Only active bookings count toward reserved capacity.
- Cancelled bookings no longer consume capacity.
- Cancellation is allowed only before the 24-hour cancellation deadline.

Booking request DTOs use Jakarta Validation to check required fields and ticket quantity. Application use cases implement business rules independently of the web layer.

`GlobalExceptionHandler` maps exceptions to structured HTTP error responses. Invalid input returns HTTP 400; missing bookings, events or venues return HTTP 404. See the OpenAPI documentation and implementation for the full error contract.

## Technologies

| Technology | Purpose |
| --- | --- |
| Java 25 | Backend language |
| Spring Boot 4.1.0 / Spring Web MVC | REST API and application configuration |
| Spring Data JPA / Hibernate | Database persistence |
| PostgreSQL 17 | Relational database |
| Maven / Maven Wrapper | Dependency management, builds and tests |
| Jakarta Validation | Request validation |
| Lombok | Boilerplate reduction |
| JUnit, Mockito | Automated tests and mocking |
| Testcontainers | PostgreSQL integration tests |
| springdoc-openapi / Swagger UI | API documentation |
| Docker / Docker Compose | Reproducible local runtime |
| Git / GitHub Actions | Version control and continuous integration |

## Architecture

The project follows hexagonal architecture (ports and adapters). The domain and application core are separated from REST and persistence infrastructure. Input ports define the supported use cases, and output ports define the persistence operations required by the core.

```text
                    HTTP / JSON
                         |
                  REST controllers
                         |
                     Input ports
                         |
               Application use cases
                         |
                    Domain models
                         |
                     Output ports
                         ^
                         |
                 Persistence adapters
                         |
             Spring Data JPA repositories
                         |
                     PostgreSQL
```

The persistence adapters implement the output ports. Dependency direction is toward the application core, rather than from the core toward concrete persistence technology.

### Project structure

```text
src/main/java/com/sporthub/booking/
  domain/
    model/
    exception/
    port/in/
    port/out/
  application/
    usecase/
  infrastructure/
    config/
    persistence/
      adapter/
      entity/
      mapper/
      repository/
    web/
      controller/
      dto/
      exception/
      mapper/
```

### Domain and application core

- Domain models: `Booking`, `BookingStatus`, `SportEvent`, `EventAvailability`, `Team`, `Venue`, `User`, `PagedResult`.
- Input ports: `CreateBookingUseCase`, `CancelBookingUseCase`, `GetBookingUseCase`, `GetSportEventsUseCase`, `GetEventAvailabilityUseCase`, `GetVenueUseCase`.
- Output ports: `BookingRepositoryPort`, `SportEventRepositoryPort`, `UserRepositoryPort`, `VenueRepositoryPort`.
- Application services: `BookingUseCaseService`, `SportEventUseCaseService`, `EventAvailabilityUseCaseService`, `VenueUseCaseService`.

The domain uses its own `PagedResult` rather than exposing Spring Data's `Page` type.

### Infrastructure

The REST controllers depend on input port interfaces. Request and response DTOs keep the HTTP contract separate from internal domain objects.

JPA entities, repositories, persistence mappers and adapters implement database access. Mappers convert between the domain model and persistence entities.

`UseCaseConfig` registers application services as Spring beans and connects the ports to their implementations. Other configuration classes provide database seeding (`DataSeeder`), API documentation (`OpenApiConfig`) and CORS (`WebConfig`).

### Example request flow

```text
POST /api/bookings
  -> BookingController
  -> CreateBookingUseCase
  -> BookingUseCaseService
  -> Repository ports
  -> Persistence adapters
  -> Spring Data JPA repositories
  -> PostgreSQL
```

## Configuration and Local Development without Docker

For direct development, install Java 25 and PostgreSQL. The Maven Wrapper provides Maven; a separate Maven installation is not required.

Create the database in PostgreSQL:

```sql
CREATE DATABASE sporthub_booking_db;
```

The application supports the following environment variables:

| Variable | Default for local development |
| --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/sporthub_booking_db` |
| `SPRING_DATASOURCE_USERNAME` | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | `postgres` |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `update` |

Set the environment variables in the shell or IDE run configuration when the defaults do not match your local database. The `.env.example` file is a configuration reference; a standalone Spring Boot process does not automatically load it.

The Docker Compose configuration supplies its own database settings and uses `postgres:5432` for communication inside the Docker network.

Hibernate creates or updates the development schema. SQL logging is enabled for development.

Before running locally, stop any Docker application container using port 8080.

Check the active JDK:

```bash
java -version
./mvnw -version
```

Start the application:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Alternatively, run `SporthubBookingApiApplication` from IntelliJ with JDK 25.

## SportHub Mobile Integration

Frontend repository: [SportHub Mobile](https://github.com/Wytse-Maker/sporthub-mobile).

For local browser testing, set the frontend `.env.local` file to:

```properties
EXPO_PUBLIC_API_BASE_URL=http://localhost:8080
```

Run the frontend on port 8081 using its README instructions.

### CORS

Centralized configuration in `WebConfig.java` applies to `/api/**`.

Allowed local browser origins:

- `http://localhost:8081`
- `http://localhost:8082`
- `http://localhost:8085`

Allowed methods: `GET`, `POST`, `PATCH`, `OPTIONS`. Request headers are allowed.

The following preflight checks were verified on 25 December 2026:

```bash
curl -i -X OPTIONS "http://localhost:8080/api/bookings/1/cancel" \
  -H "Origin: http://localhost:8085" \
  -H "Access-Control-Request-Method: PATCH"
```

Expected: HTTP 200 and `Access-Control-Allow-Origin: http://localhost:8085`.

```bash
curl -i -X OPTIONS "http://localhost:8080/api/bookings/1/cancel" \
  -H "Origin: https://example.com" \
  -H "Access-Control-Request-Method: PATCH"
```

Expected: HTTP 403 (invalid CORS request). These preflight checks do not modify any booking.

The default Docker API is bound to localhost. Physical devices require a separate trusted-LAN development configuration. The browser-based Docker integration and the earlier Android integration with a directly running backend are distinct test environments.

## Testing

### Run automated tests

Java 25 and a running Docker engine are required for the complete test suite, including PostgreSQL Testcontainers integration tests.

```bash
./mvnw clean test
```

On Windows PowerShell:

```powershell
.\mvnw.cmd clean test
```

### Verified results — 25 December 2026

| Test class | Passed |
| --- | ---: |
| `BookingUseCaseServiceTest` | 10/10 |
| `EventAvailabilityUseCaseServiceTest` | 8/8 |
| `SportEventUseCaseServiceTest` | 4/4 |
| `VenueUseCaseServiceTest` | 2/2 |
| `BookingRepositoryIntegrationTest` | 2/2 |
| `SportEventControllerTest` | 4/4 |
| **Total** | **30/30** |

```text
Tests run: 30, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Additional manually verified checks:

| Check | Result |
| --- | --- |
| Docker image build and container startup | Passed |
| PostgreSQL health check | Passed |
| Fresh database initialization and demo user ID | Passed |
| Local API availability | HTTP 200 |
| Allowed and disallowed CORS preflights | 2/2 passed |
| SportHub Mobile browser integration with Docker | 10/10 checks passed |

The Docker image build skips test execution; the automated suite was run separately with the Maven Wrapper.

### Continuous integration

The GitHub Actions workflow is located at [`.github/workflows/maven-ci.yml`](.github/workflows/maven-ci.yml). It is configured to run Maven tests on pushes to `main` and pull requests targeting `main`.

The badge at the top links to the workflow's current status. The results above refer to the verified local test run.

## Security and Known Limitations

This application is designed for local educational demonstrations, not production deployment.

- Authentication, authorization and user registration are not implemented. A user ID is not proof of identity.
- CORS controls cross-origin browser access; it does not authenticate clients.
- The API and database ports in Docker are published only on localhost.
- The default database credentials are demonstration values, not production credentials.
- Local HTTP is used; TLS and production secrets management are not configured.
- Hibernate schema updates are used instead of versioned database migrations.
- The demo event dates are not automatically refreshed in existing databases.
- Historical ticket price snapshots and real payment processing are not implemented.
- Concurrent booking behavior under production load has not been validated.

Do not expose the demo API or database to the public internet.

## Possible Future Improvements

- Implement authentication and resource-level authorization.
- Introduce versioned database migrations and production configuration.
- Strengthen concurrent booking and capacity tests.
- Expand automated API and error-response coverage.
- Add a dedicated development-data initialization profile.
- Add historical booking price snapshots.
- Optimize related-resource retrieval for the frontend.
- Consider deployment only after addressing security and operational requirements.

## Reference Documentation

- [Java](https://docs.oracle.com/en/java/)
- [Spring Boot](https://docs.spring.io/spring-boot/)
- [Maven](https://maven.apache.org/guides/)
- [PostgreSQL](https://www.postgresql.org/docs/)
- [Docker](https://docs.docker.com/)
- [Testcontainers](https://java.testcontainers.org/)
- [springdoc-openapi](https://springdoc.org/)

## AI Assistance

ChatGPT was used as a learning and development assistant for technical explanations, code suggestions, debugging, code review, refactoring, testing guidance, Docker configuration and documentation.

## Author

**Wytse Van Stichel**

Backend development portfolio project and companion API for SportHub Mobile.
