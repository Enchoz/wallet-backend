# Backend implementation steps

Review of `wallet-demo/docs/plan/04-backend-plan.md`, with the contract, schema, and testing notes from the surrounding plan. Code stays in this repo. Package root: `com.conceptgroup.wallet`. Java 17, Spring Boot 4.2.0. Do not recreate the project.

Each step compiles and keeps the tests that belong to it. Commit only that step, with the message below.

## Review

The plan is the right shape for this exercise.

- Money is integer kobo. `BigDecimal` is only the edge conversion, with `RoundingMode.UNNECESSARY`, so `10.005` is rejected and `10.500` is `10.50`.
- The wallet row is a cached sum of the ledger. `CHECK (balance_kobo >= 0)` is the last line if the service check is skipped.
- `SELECT … FOR UPDATE` on the wallet is the double-spend guard. The idempotency table is the duplicate-request guard. They solve different failures.
- Lock the wallet before the idempotency read, in one transaction. PostgreSQL `READ COMMITTED` is enough because the lock serializes the read-modify-write.
- Store business outcomes (`201`, and `422` such as insufficient funds). Do not store `400` or `404`.
- Replay returns the stored status and the stored JSON bytes, so a second request cannot credit or debit again and cannot drift the body.
- Transfers lock both wallets in ascending UUID order. The daily limit counts `DEBIT` only, on an `Africa/Lagos` calendar day. Reconciliation is a read of the signed ledger sum.

Level 1 (steps 1–8) finishes before Level 2. The three required tests land with the behavior they lock: insufficient debit, fund replay, concurrent debits.

## Decisions that stay inside the plan

Spring Boot 4.2 publishes `spring-boot-starter-webmvc` (the old `spring-boot-starter-web` is deprecated), `spring-boot-starter-flyway`, and `org.flywaydb:flyway-database-postgresql`. Testcontainers 2 uses `testcontainers-postgresql` and `testcontainers-junit-jupiter`. Jackson 3’s `JsonMapper` is the mapper on the classpath. Replay stores that mapper’s bytes and writes them back unchanged.

`Idempotency-Key` replay is a normal result, not a failure. The service returns the stored status and body, and the transaction commits without touching the balance. A unique-key collision is caught outside that transaction. PostgreSQL aborts the whole transaction on a constraint violation, so the balance update rolls back with it, and a follow-up read replays or returns `409`. The loser does not apply the movement again.

Amounts, the idempotency header, merchant, and card are validated before the wallet lock. `404` and `400` leave no idempotency row.

`CHAR(n)` in PostgreSQL is blank-padded. Hashes, card digits, and `NGN` are stored as `varchar` of the same length so comparisons do not depend on padding. Checks, uniqueness, and indexes match the schema plan.

`transfer_group_id`, `counterparty_wallet_id`, and the transfer type values are in `V1__init.sql` so Level 2 does not need a second migration.

The clock is injected (`Clock.systemUTC()`). Lagos-day math uses that instant, which is the same rule as `LocalDate.now(ZoneId.of("Africa/Lagos"))` in production and can be tested without sleeping.

Self-transfer stores `422` only after the idempotency check on the source wallet. Storing first would make a replay insert a second row.

## Steps

### 1. Dependencies, schema, money

`chore: add web, validation, jpa, postgres, and flyway`

- Starters: webmvc, validation, data-jpa, flyway, PostgreSQL, Flyway PostgreSQL module, Testcontainers.
- `application.properties` as in the plan. Hibernate `ddl-auto=validate`. Open-in-view off.
- `V1__init.sql`: `wallets`, `wallet_transactions`, `idempotency_records`, balance and amount checks, unique username, unique `(wallet_id, idempotency_key)`, history index.
- `Money` plus unit tests for scale, sign, and the ₦1,000,000 cap.
- Context test boots on PostgreSQL 16 via Testcontainers and sees the migrated tables.

Done when `./mvnw test` passes for the boot test and `MoneyTest`.

### 2. Create and fetch wallets

`feat: create and fetch wallets`

- `POST /api/wallets`, `GET /api/wallets`, `GET /api/wallets/{id}`, `GET /api/wallets/by-username/{username}`.
- Trim username and full name. Pattern `^[A-Za-z0-9_]{3,30}$`. Full name 1–100. New balance `0.00`, currency `NGN`.
- Unique username violation becomes `409` `USERNAME_TAKEN`, including two parallel creates.
- Unknown id or username is `404` `WALLET_NOT_FOUND`.
- List is newest wallet first.
- Error body matches the contract. Bean validation is `400` `VALIDATION_ERROR` with `fields`.
- CORS allows `app.cors.allowed-origins`.

Done when create, list, get by id, get by username, duplicate username, and a validation failure pass against Testcontainers.

### 3. Fund and ledger row

`feat: fund a wallet and write a ledger entry`

- `POST /api/wallets/{id}/funds` requires `Idempotency-Key`.
- Parse the amount with `Money.parse` before locking the wallet.
- One transaction: lock the wallet, add kobo, insert `FUND` with `balance_after_kobo` and the key.
- Missing wallet is `404` and stores nothing. Bad amount is `400` and stores nothing.
- Optional description, blank stored as null, max 255.

Done when a fund of `10.50` leaves balance `10.50` and one ledger row whose balance-after matches. A second fund with a different key credits again.

### 4. Idempotent fund replay

`feat: replay funds with the same idempotency key`

- `IdempotencyService.begin` returns proceed, returns the stored response, or throws `IDEMPOTENCY_KEY_REUSED`.
- `complete` stores status and the exact JSON for `201`.
- Same key and same canonical body (kobo, description, operation) returns the stored `201` and the same transaction id. Balance moves once.
- Same key and a different amount returns `409`. The stored row is unchanged.
- Hash is SHA-256 hex of a canonical JSON payload, not the raw HTTP bytes.

Done when the required replay test passes, including the different-body `409`.

### 5. Debit without overdrawing

`feat: debit a wallet without overdrawing it`

- `POST /api/wallets/{id}/debits`. Merchant required, 1–100. `cardLast4` matches `^[0-9]{4}$`.
- Same lock and idempotency rules. Insufficient funds stores `422` `INSUFFICIENT_FUNDS`, writes no ledger row, and a replay returns that `422`.
- The wallet lock is `PESSIMISTIC_WRITE`.

Done when the required oversized-debit test passes: fund `100.00`, debit `100.01`, `422`, balance still `100.00`, no debit row.

### 6. Concurrent debits

`test: concurrent debits cannot overdraw the wallet`

- Two debits of `80.00` against a `100.00` balance, different idempotency keys, started together with a `CountDownLatch`.
- One `201`, one `422`, balance `20.00`, one fund and one debit in the ledger.
- No `@Transactional` on the test class. Real HTTP, real commit, PostgreSQL.

Done when that test passes without loosened assertions.

### 7. History

`feat: list transactions newest first`

- `GET /api/wallets/{id}/transactions` returns a JSON array, `created_at DESC, id DESC`.
- Unknown wallet is `404`. Read without a write lock.
- The insufficient-debit test also asserts the history API shows the fund only.

Done when a later movement is returned before an earlier one.

### 8. How to run

`docs: explain how to run the api and the tests`

- `README.md` and `.env.example` (`DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`, `CORS_ALLOWED_ORIGINS`).
- Do not commit a real `.env`.
- State how money is stored, the three tests, and cases not automated yet.

Done when a new reader can create the database, run `mvnw.cmd spring-boot:run`, and run `mvnw.cmd test`.

### 9. Transfers

`feat: transfer money between two wallets`

- `POST /api/wallets/{id}/transfers`. Idempotency key is the source wallet’s.
- Unknown destination is `404` and is not stored. Same wallet is `422` `SELF_TRANSFER` after the idempotency check.
- Lock both rows in ascending UUID order. Debit source and credit destination, or neither.
- Two ledger rows share `transferGroupId` and point at each other. The ₦1,000,000 cap still applies.
- Response has `transferGroupId`, `sourceTransaction`, and `destinationTransaction`.

Done when a transfer moves the same kobo on both sides, a replay does not move it twice, self-transfer stores `422`, and opposite transfers do not deadlock.

### 10. Pagination

`feat: paginate transaction history`

- `GET /api/wallets/{id}/transactions?page=0&size=20` returns `items`, `page`, `size`, `totalItems`, `totalPages`.
- Default size 20, maximum 100.

Done when page boundaries and the newest-first order hold, and earlier history assertions read `items`.

### 11. Daily debit limit

`feat: enforce the Lagos daily debit limit`

- After the idempotency check, inside the locked debit, sum today’s `DEBIT` rows in `[dayStart, dayEnd)` for `Africa/Lagos`.
- If `spent + amount > 20_000_000` kobo, store `422` `DAILY_DEBIT_LIMIT_EXCEEDED` and do not insert a ledger row.
- Transfers are not part of the sum. A debit timestamped before today’s Lagos midnight does not count.

Done when a debit that would pass ₦200,000 is rejected and the balance is unchanged, and a prior-day debit does not consume today’s limit.

### 12. Reconciliation

`feat: reconcile the ledger against the stored balance`

- `GET /api/wallets/{id}/reconciliation` is read-only.
- `computedBalance` is the signed sum: plus `FUND` and `TRANSFER_IN`, minus `DEBIT` and `TRANSFER_OUT`.
- Return both naira strings, `balanced`, and `transactionCount`.

Done when a scripted fund, debit, and transfer reports `balanced: true`.

### 13. Docker

`chore: run the api and postgres with compose`

- Multi-stage `Dockerfile` (Maven package, then a JRE, port 8080).
- `docker-compose.yml`: PostgreSQL 16 with a health check, API wired to `jdbc:postgresql://db:5432/wallet`, port 8080 published.
- README notes `docker compose up --build` and `docker compose up db`.

Done when the Compose file matches that run shape. Image build is optional in this session if Docker Hub is slow; the file is the deliverable the plan asks to commit.

## Production notes kept visible in the code

- Balance is a cache of the ledger. Reconciliation exists to prove it.
- The row lock and the idempotency table are separate mechanisms.
- The check constraint is the backstop, not the error the client is meant to see.
- No authentication. That is the first production gap, stated in the README.
