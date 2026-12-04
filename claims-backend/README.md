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
