# AI Working Journal

## 2026-12-07

- **User asked:** Review the proposed Java/Spring/PostgreSQL/Flyway/Security/REST/Kafka stack against the Chubb APAC assessment and recommend where to start.
- **AI recommended:** Start with a modular monolith and prioritize claim lifecycle, staff workload, and liability exposure. Use REST for synchronous workflow; defer Kafka unless an implemented asynchronous consumer needs it.
- **User accepted:** Asked to start implementation after that direction was explained.
- **AI inspected:** The starter project had only the Spring Boot entry point and context-load test. The first `mvnw test` failed because JPA/Flyway had no datasource URL; Docker was unavailable in the environment.
- **Accepted implementation decisions:** Use package-by-feature within one Spring application; add a Flyway-managed claims/activity schema, explicit claim transitions, REST endpoints, and workload aggregation. Use in-memory H2 by default for a no-Docker local run, while retaining PostgreSQL as the intended deployment database.
- **Challenged/overrode:** Deferred policy administration, document storage, OIDC integration, and reporting projections to keep the first slice focused. Did not add Kafka before there is an implemented asynchronous use case that needs it.
- **Verification:** `.\mvnw.cmd test` passes (5 tests). A local HTTP smoke test submitted, assigned, reviewed, approved, and settled a claim; activity history and zero open exposure after settlement were verified.
- **Follow-up requested:** Continue implementation while PostgreSQL is being installed.
- **Follow-up implementation:** Added Spring Security HTTP Basic demo accounts configured through environment variables; claimants can access only claims associated with their authenticated username, staff identity comes from the authenticated principal, officers are limited to their assigned queue, and managers can assign claims and view team workload.
- **Security trade-off:** Kept identity provisioning in-memory and limited to the local assessment demo instead of implementing a full OIDC provider integration. Production must integrate the organization's identity provider and TLS.
- **Verification:** `.\mvnw.cmd test` passes (7 tests), including HTTP tests for 401/403 responses, claimant ownership, and staff role restrictions.
- **Database decision change:** PostgreSQL installation was taking too long, so the user chose SQL Server. Replaced the PostgreSQL driver/Flyway module with SQL Server support, retained H2 for tests in SQL Server compatibility mode, and split Flyway migrations by vendor.
- **Verification:** `.\mvnw.cmd clean test` passed (7 tests) with the H2 migration in SQL Server compatibility mode. The user then ran the app against SQL Server: Flyway applied V1, Hibernate validated the schema, and Spring Boot started. Flyway warned that SQL Server 17 is newer than its verified 16.0 version.
- **Kafka scope change:** After initially deferring Kafka to protect the MVP timeline, the user asked to add it before the live API smoke test. Added a transactional outbox and an opt-in Kafka publisher for claim lifecycle activities; REST remains synchronous for the user-facing workflow.
- **Event design:** Persist minimal lifecycle events in the same transaction as claim/activity changes. The publisher sends them keyed by claim ID; publishing is at-least-once, so downstream consumers must deduplicate by event ID. Kafka stays disabled by default for local runs without a broker.
- **Verification:** `.\mvnw.cmd -q clean test` passed (9 tests), including outbox persistence and Kafka publisher acknowledgement/failure behavior using a mocked producer. The new SQL Server V2 migration and delivery to a live Kafka broker still need local verification.
- **Assessment gap identified:** The brief asks claims staff to pick up incoming work. Existing manager assignment did not let officers self-assign, so the user approved adding a constrained pickup action for unassigned submitted claims.
- **Pickup behavior:** Added an officer-only `POST /api/v1/claims/{id}/pickup`; it accepts only unassigned `SUBMITTED` claims. The existing optimistic version check protects concurrent pickups, which return HTTP 409 on conflict. Manager assignment/reassignment remains available.
- **Verification:** `.\mvnw.cmd -q clean test` passes (12 tests), including domain, service, and HTTP authorization coverage for officer pickup.
