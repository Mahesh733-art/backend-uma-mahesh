# AI Working Journal

## 2026-12-07

- **User asked:** Review the proposed Java/Spring/PostgreSQL/Flyway/Security/REST/Kafka stack against the Chubb APAC assessment and recommend where to start.
- **AI recommended:** Start with a modular monolith and prioritize claim lifecycle, staff workload, and liability exposure. Use REST for synchronous workflow; defer Kafka unless an implemented asynchronous consumer needs it.
- **User accepted:** Asked to start implementation after that direction was explained.
- **AI inspected:** The starter project had only the Spring Boot entry point and context-load test. The first `mvnw test` failed because JPA/Flyway had no datasource URL; Docker was unavailable in the environment.
- **Accepted implementation decisions:** Use package-by-feature within one Spring application; add a Flyway-managed claims/activity schema, explicit claim transitions, REST endpoints, and workload aggregation. Use in-memory H2 by default for a no-Docker local run, while retaining PostgreSQL as the intended deployment database.
- **Challenged/overrode:** Deferred policy administration, document storage, OIDC integration, and reporting projections to keep the first slice focused. Did not add Kafka before there is an implemented asynchronous use case that needs it.
- **Verification:** `.\mvnw.cmd test` passes (5 tests). A local HTTP smoke test submitted, assigned, reviewed, approved, and settled a claim; activity history and zero open exposure after settlement were verified.
- **Known limitation:** Authentication and authorization are not part of this first implementation. In particular, officer IDs are not authenticated identities, and claimant ownership is not enforced; this must be addressed before public deployment.
