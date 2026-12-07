# Claims Management Backend

A Java 17 / Spring Boot modular monolith for the Chubb APAC take-home assessment. The first implementation focuses on a claim's lifecycle, its activity history, and staff workload/exposure queries. It deliberately keeps the claim workflow and its persistence in one application and one database transaction boundary.

## Run locally

The default profile uses an in-memory H2 database so the application can start without Docker or a separate database:

```powershell
.\mvnw.cmd test
$env:CLAIMANT_PASSWORD = "set-a-local-password"
$env:OFFICER_PASSWORD = "set-a-local-password"
$env:MANAGER_PASSWORD = "set-a-local-password"
.\mvnw.cmd spring-boot:run
```

The local demo uses HTTP Basic authentication with three in-memory users: `claimant@example.com`, `officer@example.com`, and `manager@example.com`. Passwords have no source-code defaults and must be provided through environment variables. Usernames can also be overridden with `CLAIMANT_USERNAME`, `OFFICER_USERNAME`, and `MANAGER_USERNAME`.

For SQL Server, create an empty `claims` database and an application login with permission to apply Flyway DDL migrations. Then provide the connection settings:

```powershell
$env:DB_URL = "jdbc:sqlserver://localhost:1433;databaseName=claims;encrypt=true;trustServerCertificate=true"
$env:DB_USERNAME = "claims_app"
$env:DB_PASSWORD = "<local password>"
$env:CLAIMANT_PASSWORD = "set-a-local-password"
$env:OFFICER_PASSWORD = "set-a-local-password"
$env:MANAGER_PASSWORD = "set-a-local-password"
.\mvnw.cmd spring-boot:run
```

The JDBC URL above is for local development; `trustServerCertificate=true` should not be used as a production TLS configuration. SQL Server authentication must be enabled for the configured username and password. Flyway creates the claims tables on startup; do not create them manually. Hibernate validates the migrated schema and does not create or update tables.

The default H2 database uses SQL Server compatibility mode for fast local tests. Flyway selects a vendor-specific migration directory (`h2` or `sqlserver`) from the configured database.

## Kafka claim events

Each claim activity is written to a transactional outbox in the same database transaction as the claim update. The outbox payload contains claim identifiers, market/type, activity/status, and event time; it does not include claimant contact details or incident descriptions. When enabled, a background publisher sends pending events to the `claims.lifecycle.v1` Kafka topic, keyed by claim ID.

Kafka publishing is disabled by default so the API can run without a broker. While disabled, new events remain pending in the outbox. To enable publishing, start Kafka, ensure the topic exists, and set these variables before starting the application:

```powershell
$env:KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
$env:CLAIMS_KAFKA_ENABLED = "true"
```

The outbox retries failed sends and records attempt counts/errors. Publishing is at-least-once: a process failure after Kafka acknowledges an event but before the outbox is marked published can cause a duplicate, so consumers should be idempotent using the event ID. Provision topics and consumer groups through the platform in production.

## API

All endpoints are under `/api/v1`:

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/claims` | Submit a motor or property claim |
| `GET` | `/claims/{id}` | Retrieve a claim by ID |
| `GET` | `/claims/{id}/activities` | Retrieve the claim's activity timeline |
| `GET` | `/claims` | Search claims by status, market, or assigned officer; paginated |
| `POST` | `/claims/{id}/pickup` | Let a claims officer take an unassigned submitted claim |
| `POST` | `/claims/{id}/assignment` | Assign or reassign a submitted/in-review claim |
| `POST` | `/claims/{id}/review` | Start review as the assigned officer |
| `POST` | `/claims/{id}/information-requests` | Ask the claimant for information |
| `POST` | `/claims/{id}/information` | Provide requested information |
| `POST` | `/claims/{id}/decisions` | Approve or reject a claim |
| `POST` | `/claims/{id}/settlement` | Settle an approved claim |
| `GET` | `/workload?market=SG` | Open-claim counts and estimated exposure grouped by market, currency, officer, and status |

Submission example:

```json
{
  "claimantName": "Alex Tan",
  "market": "SG",
  "type": "MOTOR",
  "incidentDate": "2026-12-01",
  "incidentDescription": "Vehicle damage in a parking area",
  "currency": "SGD",
  "estimatedLiability": 1500.00
}
```

Claimant email is taken from the authenticated username; clients cannot submit a claim on behalf of another identity. Claimants may retrieve and provide information only for claims they own. Claims officers can search claims and perform workflow actions only as the assigned officer. Managers can assign claims and view the team workload. The API returns 401 for unauthenticated requests and 403 when a role or ownership check fails.

Officers can pick up only unassigned claims in `SUBMITTED` status. The claim version prevents concurrent pickups from both succeeding; a losing request receives HTTP 409. Managers retain the separate assignment/reassignment operation.

The lifecycle is `SUBMITTED → IN_REVIEW → AWAITING_INFORMATION → IN_REVIEW → APPROVED/REJECTED → SETTLED`. Assignment and review actions are checked by the domain model. Invalid transitions return HTTP 409; missing claims return HTTP 404; invalid requests return HTTP 400. Each successful transition and claimant submission is written to `claim_activities` in the same transaction as the claim update.

Exposure is an estimate on each claim and is aggregated only within the same market/currency grouping. Rejected and settled claims are excluded from open exposure. The workload endpoint returns status-level rows, so the caller can compose team or officer totals without mixing currencies.

## Scope and next steps

This is an assessment MVP, not a production deployment. The in-memory accounts and HTTP Basic authentication are for local demonstration only. Replace them with the organization's OIDC identity provider, enforce TLS, and provision accounts through a managed identity system before deployment. REST handles synchronous claim commands and queries; Kafka carries committed lifecycle events for downstream notifications or reporting. Attachments, policy validation, and separate deployable services are outside the first slice.

The initial SQL Server migration is `src/main/resources/db/migration/sqlserver/V1__create_claims.sql`; the H2 test migration is under `src/main/resources/db/migration/h2`. Make future schema changes using new Flyway migrations rather than editing an applied migration.
