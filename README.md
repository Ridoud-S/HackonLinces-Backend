# FlightCrew — HackonLinces Backend

REST API backend for **FlightCrew**, an aviation application built for the **HackonLinces** hackathon at **Tecnológico Nacional de México (TecNM) en Celaya**.

FlightCrew helps pilots and evaluators record, manage, and synchronize post-flight evaluations. This backend handles offline-first data synchronization between the **Flutter** mobile client (using [Hive](https://docs.hivedb.dev/) for local storage) and **Azure SQL Database**, with automated CI/CD deployment to **Azure Web App**.

---

## Features

- **Offline-first synchronization** — Accepts batched flight evaluations created offline on mobile devices, deduplicates records by `flightNumber` and `evaluatorId`, and marks them as synced.
- **Per-device sync status** — Exposes pending, synced, and conflict counts for a given `deviceId`.
- **Manual pending sync** — Triggers reprocessing of evaluations still marked as `"pending"`.
- **Stateless API security** — HTTP Basic authentication with role-based access control (`API` and `ADMIN` roles) via Spring Security 6.
- **Cloud-ready configuration** — Environment-variable driven Azure SQL Server connection with HikariCP pooling.
- **Observability & resilience scaffolding** — Preconfigured Spring Boot Actuator, Prometheus/Micrometer metrics (`SyncMetrics`), and exponential-backoff `RetryTemplate` (`RetryConfig`).
- **Shared Flutter models** — Includes ready-to-use Dart/Hive model files (`Evaluation.dart` and `User.dart`) matching the backend JSON schema.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Language & Runtime | Java 17 |
| Framework | Spring Boot 3.2.5 (Web, Data JPA, Security, Validation, Actuator, Cache) |
| Database | Azure SQL Server (`mssql-jdbc`, Hibernate `SQLServerDialect`, HikariCP) |
| Metrics | Micrometer + Prometheus |
| Resilience & Caching | Spring Retry, Caffeine |
| Mobile Client Models | Flutter / Dart with Hive (`TypeAdapter` included inline) |
| Build Tool | Maven 3.9+ (Maven Wrapper included) |
| CI/CD & Hosting | GitHub Actions → Azure Web App (`backendfligthcrow`) |

---

## Project Structure

```text
HackonLinces-Backend/
├── .github/workflows/
│   └── main_backendfligthcrow.yml   # GitHub Actions CI/CD pipeline for Azure Web App
├── BackendDemoOptimen/              # Spring Boot Maven project
│   ├── mvnw / mvnw.cmd              # Maven Wrapper scripts
│   ├── pom.xml                      # Project dependencies and build config
│   └── src/
│       ├── main/
│       │   ├── java/com/FlightCrew/
│       │   │   ├── BackendDemoOptimenApplication.java
│       │   │   ├── config/          # SecurityConfig, RetryConfig, SyncConfig
│       │   │   ├── controller/      # SyncController (/api/sync)
│       │   │   ├── dto/             # EvaluationDTO, SyncRequestDTO, SyncResponseDTO, SyncStatusDTO
│       │   │   ├── exception/       # SyncException
│       │   │   ├── model/           # Evaluation, SyncControl JPA entities
│       │   │   ├── monitoring/      # SyncMetrics (Micrometer counters & timer)
│       │   │   ├── repository/      # EvaluationRepository, SyncControlRepository
│       │   │   └── service/         # MobileSyncService, SyncService, EvaluationService
│       │   └── resources/
│       │       └── application.properties
│       └── test/java/com/FlightCrew/
│           └── BackendDemoOptimenApplicationTests.java
├── Evaluation.dart                  # Flutter Hive model + TypeAdapter (typeId: 0)
└── User.dart                        # Flutter Hive model + TypeAdapter (typeId: 1)
```

---

## Getting Started

### Prerequisites

- **Java 17** (JDK 17)
- **Maven 3.9+** (or use the bundled `./mvnw` / `.\mvnw.cmd`)
- **Azure SQL Server** or a local **SQL Server** instance

### Environment Variables

Configure the following environment variables before starting the application:

| Variable | Description | Default |
| --- | --- | --- |
| `DB_URL` | JDBC URL for SQL Server / Azure SQL | `jdbc:sqlserver://localhost:1433;database=optidatabase;encrypt=true;trustServerCertificate=false;loginTimeout=30;` |
| `DB_USERNAME` | Database username | `your-db-username` |
| `DB_PASSWORD` | Database password | `your-db-password` |
| `JPA_DDL_AUTO` | Hibernate schema strategy (`update`, `validate`, `none`) | `update` |
| `FLYWAY_ENABLED` | Enable Flyway migrations | `false` |
| `ADMIN_USERNAME` | Admin account username (`ADMIN` role) | `admin` |
| `ADMIN_PASSWORD` | Admin account password | `change-me` |
| `API_CLIENT_USERNAME` | Mobile client username (`API` role) | `api-client` |
| `API_CLIENT_PASSWORD` | Mobile client password | `change-me` |
| `JPA_SHOW_SQL` | Log generated SQL statements | `false` |
| `HIBERNATE_SQL_LOG` | Log level for `org.hibernate.SQL` | `INFO` |
| `HIBERNATE_BIND_LOG` | Log level for `org.hibernate.orm.jdbc.bind` | `INFO` |

Optional sync tuning properties (in `application.properties` or environment):

- `sync.max-retries` (default: `3`)
- `sync.initial-backoff` in ms (default: `1000`)
- `sync.max-backoff` in ms (default: `10000`)
- `sync.backoff-multiplier` (default: `2.0`)
- `azure.sql.sync.interval` in ms (default: `300000`)

> **Security note:** Always override `ADMIN_PASSWORD` and `API_CLIENT_PASSWORD` with strong credentials in production environments.

### Run Locally

1. Clone the repository:

   ```bash
   git clone https://github.com/your-username/HackonLinces-Backend.git
   cd HackonLinces-Backend/BackendDemoOptimen
   ```

2. Export the required environment variables:

   ```bash
   # Linux / macOS
   export DB_URL="jdbc:sqlserver://<server>.database.windows.net:1433;database=<db>;encrypt=true;trustServerCertificate=false;loginTimeout=30;"
   export DB_USERNAME="<username>"
   export DB_PASSWORD="<password>"
   export ADMIN_USERNAME="admin"
   export ADMIN_PASSWORD="<strong-admin-password>"
   export API_CLIENT_USERNAME="api-client"
   export API_CLIENT_PASSWORD="<strong-api-password>"
   ```

   ```powershell
   # Windows PowerShell
   $env:DB_URL="jdbc:sqlserver://<server>.database.windows.net:1433;database=<db>;encrypt=true;trustServerCertificate=false;loginTimeout=30;"
   $env:DB_USERNAME="<username>"
   $env:DB_PASSWORD="<password>"
   $env:ADMIN_USERNAME="admin"
   $env:ADMIN_PASSWORD="<strong-admin-password>"
   $env:API_CLIENT_USERNAME="api-client"
   $env:API_CLIENT_PASSWORD="<strong-api-password>"
   ```

3. Build and run the application:

   ```bash
   ./mvnw spring-boot:run
   ```

   On Windows:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

4. Package the JAR:

   ```bash
   ./mvnw clean package -DskipTests
   ```

---

## API Reference

### Authentication

All endpoints use **stateless HTTP Basic authentication**:

- `/api/sync/**` — Requires role `API` or `ADMIN`
- `/actuator/**` — Requires role `ADMIN`

Example header:

```text
Authorization: Basic <base64(username:password)>
```

### Endpoints

#### 1. Sync Evaluations from Mobile Device

`POST /api/sync`

Receives a batch of flight evaluations from a Flutter client. Evaluations that already exist (matching both `flightNumber` and `evaluatorId`) are skipped. New records are assigned a UUID if `id` is empty, stamped with `deviceId` and `lastModified`, and saved with `syncStatus = "synced"`.

**Request Body:**

```json
{
  "deviceId": "pixel-7-001",
  "lastSyncToken": null,
  "evaluations": [
    {
      "evaluatorName": "Capt. Ana López",
      "evaluatorId": "EVAL-001",
      "evaluatedName": "FO Carlos Pérez",
      "evaluatedId": "PIL-042",
      "flightNumber": "FC104",
      "destination": "MMMX",
      "evaluationDate": "2026-12-29T10:30:00",
      "score": 92,
      "evaluatedAreas": ["Preflight", "Takeoff", "Approach", "Landing"],
      "status": "Approved"
    }
  ]
}
```

> **Note:** Send `evaluationDate` as a local ISO-8601 timestamp without a trailing `Z` (e.g., `2026-12-29T10:30:00`) so Jackson deserializes it cleanly into `LocalDateTime`.

**Success Response (`200 OK`):**

```json
{
  "status": "success",
  "message": "Procesadas 1 evaluaciones. Errores: 0"
}
```

**Error Responses:**
- `400 Bad Request` — Missing `deviceId` or `SyncException`
- `500 Internal Server Error` — Unexpected server error

---

#### 2. Get Device Sync Status

`GET /api/sync/status/{deviceId}`

Returns synchronization counts for the specified device.

**Success Response (`200 OK`):**

```json
{
  "deviceId": "pixel-7-001",
  "pendingCount": 0,
  "syncedCount": 5,
  "conflictCount": 0,
  "lastUpdated": "2026-12-29T10:35:00",
  "totalCount": 5,
  "hasPendingSync": false,
  "hasConflicts": false
}
```

---

#### 3. Trigger Manual Pending Sync

`POST /api/sync/manual-sync`

Reprocesses all evaluations in the database currently in `"pending"` status, marking them `"synced"` on success or `"conflict"` on failure.

**Success Response (`200 OK`):**

```json
{
  "status": "success",
  "message": "Sincronización manual completada"
}
```

---

## Flutter Integration

The root directory includes the two Dart data models shared with the Flutter mobile app:

- **[`Evaluation.dart`](Evaluation.dart)** (`typeId: 0`) — Maps to the backend `Evaluation` entity and includes `isSynced` locally to track whether each offline evaluation has been uploaded.
- **[`User.dart`](User.dart)** (`typeId: 1`) — Represents local user credentials and role (`"evaluator"` or `"pilot"`).

Both files include inline Hive `TypeAdapter` implementations (`EvaluationAdapter` and `UserAdapter`), so they can be dropped directly into `lib/models/` and registered at startup without running `build_runner`:

```dart
Hive.registerAdapter(EvaluationAdapter());
Hive.registerAdapter(UserAdapter());
```

If you prefer regenerating adapters with `hive_generator`, add `part 'evaluation.g.dart';` / `part 'user.g.dart';` back and remove the inline adapter classes.

---

## Deployment

Pushes to `main` (or manual `workflow_dispatch`) trigger `.github/workflows/main_backendfligthcrow.yml`, which:

1. Sets up Microsoft JDK 17.
2. Runs `mvn clean install` inside `BackendDemoOptimen/`.
3. Uploads the generated JAR artifact.
4. Logs in to Azure via OIDC secrets and deploys to the `backendfligthcrow` Azure Web App (`Production` slot).

Ensure all required database and security environment variables are configured under **Azure Web App → Configuration → Application settings**.

---

## Planned Improvements

- Wire up JWT authentication (`jjwt` dependencies are already included in `pom.xml`) in place of HTTP Basic auth.
- Integrate `RetryTemplate`, `SyncMetrics`, and `SyncControl` persistence directly into `SyncService`.
- Enable Spring Cache (`@EnableCaching`) and configure cache eviction on sync updates.
- Add Flyway SQL migration scripts under `src/main/resources/db/migration` for reproducible schema management.
- Add unit and integration tests using JUnit 5, MockMvc, and H2/Testcontainers.
- Add a global `@RestControllerAdvice` exception handler and standardize API response messages in English.

---

## Acknowledgments

Built during **HackonLinces** at **Tecnológico Nacional de México (TecNM) en Celaya**.
