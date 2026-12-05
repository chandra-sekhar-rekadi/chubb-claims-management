# Claims backend (Spring Boot 3, Java 17, Oracle)

REST API for the Angular claims portal.

| Method | Path | Notes |
|---|---|---|
| POST | `/api/auth/login` | `{username, password}` → `{token, username, fullName}` (JWT, 2h) |
| GET | `/api/policies` | policies of the logged-in user |
| GET | `/api/claims` | claims on the logged-in user's policies, newest first |
| POST | `/api/claims` | register a claim; returns the generated claim ID (`C` + 11 digits) |

All other endpoints need `Authorization: Bearer <token>`. Every claim field is mandatory (Bean Validation + `NOT NULL` columns).
Business rules on `POST /api/claims`: policy must belong to the user and be ACTIVE and unexpired; loss date not in the
future and inside the policy period.

## Run

1. Create the tables: run `oracle/schema.sql` (as the application schema owner).
2. Configure (defaults in `application.yml`): `DB_URL` (default `jdbc:oracle:thin:@//localhost:1521/XEPDB1`), `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (32+ chars).
3. `mvn spring-boot:run` → http://localhost:8080 (needs JDK 17+ and Maven).

On first start, with `SEED_DEMO_DATA=true` (default) and an empty `userdetails`, demo data is inserted:
logins `aisha / Pass@123` and `ravi / Ravi@123` (passwords are stored BCrypt-hashed). Set `SEED_DEMO_DATA=false` afterwards or in production.

Filtering/sorting of the claims grid is done in the Angular app. Hibernate `ddl-auto` is `none`: the schema file is the source of truth.


# V2 additions: claim tracking, staff workflow, dashboard, Kafka events

Copy the folders in this package over your existing `claims-backend` and `claims-frontend`
(same relative paths). Files marked **REPLACE** overwrite your current file; everything else is **NEW**.

## 1. Apply

1. **Database** – run `oracle/V2_workflow_migration.sql` as `CLAIMS` (after your existing `schema.sql`).
   It adds `role` to `userdetails`, `status` + `updated_on` to `claimdetails`, and 8 new tables
   (`claimassignment`, `claimassessment`, `claimdecision`, `claimsettlement`, `claiminforequest`,
   `claiminforesponse`, `claimhistory`, `notifications`). Every column is NOT NULL (optional data = a child-table row).
2. **Backend** – copy `backend/claims-backend/**`, run `mvn spring-boot:run`. On start-up `WorkflowDemoSeeder` creates the staff
   logins and moves a few demo claims through the workflow (only if no claim was ever assigned).
3. **Frontend** – copy `frontend/claims-frontend/**`, run `npm start`. No new npm packages.
4. *(optional)* Kafka: `docker compose -f docker-compose.kafka.yml up -d`, then start the backend with `KAFKA_ENABLED=true`.

Logins: customers `aisha / Pass@123`, `ravi / Ravi@123` · staff `officer1 / Officer@123`, `officer2 / Officer@456`, `manager1 / Manager@123`.

## 2. Lifecycle

```
SUBMITTED --pick up--> UNDER_REVIEW <--claimant replies-- INFO_REQUESTED
                          |  \--officer asks------------------^
                          v
                       ASSESSED --approve--> APPROVED --settle--> SETTLED
                          \--reject--> REJECTED
```

## 3. What the brief asks for -> where it is

| Brief | Screen / API |
|---|---|
| Claimant reports an incident | existing claim intimation (unchanged) |
| Claimant **tracks** the claim | `/claims/:claimId` (stepper + timeline) · `GET /api/claims/{id}`; status column + Track link in the claim grid |
| Claimant **provides additional info when asked** | reply box on the tracking page · `POST /api/claims/{id}/info-requests/{reqId}/response` |
| Claimant **receives decisions** | decision panel on the tracking page + notification bell · `GET /api/notifications` |
| Staff **pick up incoming claims** | `/staff/claims` "Unassigned queue" · `POST /api/staff/claims/{id}/pickup` (409 if someone else got it first) |
| Staff **review and assess** | `/staff/claims/:claimId` · `POST .../request-info`, `POST .../assessment` |
| Staff **progress to settlement or rejection** | `POST .../decision` (APPROVED needs amount <= assessed), `POST .../settlement` |
| Staff **see team workload and performance** | `/staff/dashboard` team table: assigned / in progress / awaiting claimant / closed / settled / rejected / avg days to decision · `GET /api/staff/dashboard` |
| Managers: **outstanding liability exposure** | dashboard KPIs + liability by line of business and by nature of loss · same endpoint |
| Both user types, one Angular app | `role` in JWT + login response; `roleGuard` on routes; role-aware header menu |

**Liability exposure** per open claim: claimant's estimate until assessed, then the assessed amount, then the approved amount;
SETTLED and REJECTED claims carry 0. "Outstanding liability" = sum over open claims.

## 4. REST vs Kafka (be ready to explain)

* **REST** – everything the user waits on and needs an immediate answer/validation for: login, register, pick up, assess, decide,
  settle, dashboard reads. Each action returns the refreshed claim, so the UI never guesses state.
* **Kafka** – the fan-out *after* a state change: topic `claims.events` (key = claimId, so each claim's events stay ordered),
  consumer `NotificationConsumer` writes the `notifications` rows. Today the only consumer is notifications; email/SMS, audit
  export or analytics would be extra consumer groups with no change to the claim code.
* `app.kafka.enabled=false` (default) runs the same handler in-process inside the DB transaction, so the app runs with no broker.
  `true` publishes after commit.
* Concurrency: a status change is `UPDATE ... WHERE status = <expected>`; 0 rows -> 409. `claimassignment.claim_id` is a primary key,
  so two officers can never own the same claim.

## 5. Files

**NEW – backend** (`com/chubb/claims/...`): `domain/{Role,ClaimStatus,Decision}`, `dto/{WorkflowRequests,WorkflowViews}`,
`events/*` (7 files), `config/KafkaConfig`, `security/RoleGuard`, `service/{ClaimWorkflowService,ClaimQueryService,NotificationService}`,
`web/{CurrentUser,ClaimTrackingController,StaffClaimController,NotificationController}`, `seed/WorkflowDemoSeeder`.

**REPLACE – backend**: `pom.xml` (adds `spring-kafka`), `application.yml` (kafka settings), `domain/UserAccount` (role),
`domain/Claim` (status, updatedOn), `dto/{ClaimResponse,LoginResponse}`, `security/{JwtService,AuthInterceptor}`,
`service/{AuthService,ClaimService}`.

**NEW – frontend**: `models/workflow.models.ts`, `services/workflow.service.ts`, `core/role.guard.ts`, `shared/claim-timeline.component.ts`,
`notifications/notifications.component.ts`, `claims/claim-track.component.ts`, `staff/{staff-dashboard,staff-queue,staff-claim}.component.ts`,
`styles-workflow.css`.

**REPLACE – frontend**: `app.routes.ts`, `shell/shell.component.ts`, `login/login.component.ts`, `core/auth.service.ts`,
`models/models.ts`, `claims/claim-list.component.ts` (status column/filter, Track link), `claims/claim-intimation.component.ts`
(success box links to tracking), `styles.css` (one `@import` line added at the top).

## 6. Not built / with more time

Transactional outbox for Kafka publishing (a broker outage right after commit loses that notification); websockets/SSE instead of 30-second
polling for the bell; document upload for claim evidence; pagination on staff grids (filters are server-side but lists are unpaged);
unit/integration tests (Testcontainers Oracle + Kafka); sum insured / policy limits on the approval check.
