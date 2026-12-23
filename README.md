# ledger-api

[![CI](https://github.com/yuj11nn/ledger-api/actions/workflows/ci.yml/badge.svg)](https://github.com/yuj11nn/ledger-api/actions/workflows/ci.yml)

Payments and accounts service with **double-entry bookkeeping**. The goal: every transfer is an atomic pair of postings, and account balances match to the cent even under heavy concurrent load.

> 🚧 **Work in progress.** The project skeleton, PostgreSQL setup and test infrastructure are in place; the domain is being built step by step.

## Goals

- **Double-entry transfers**: each transfer writes a debit and a credit posting in one transaction; the sum of all postings is always zero.
- **Correct under concurrency**: no lost updates or negative balances when many transfers hit the same account at once.
- **Idempotent API**: retrying a request with the same idempotency key never moves money twice.
- **Events**: completed transfers are published to Kafka for downstream consumers.
- **Tested on real infrastructure**: integration tests run against PostgreSQL in Testcontainers, including parallel-transfer race tests.

## Stack

Java 21 · Spring Boot 4 · Spring Data JPA (Hibernate) · PostgreSQL 17 · Flyway · Bean Validation · JUnit 5 · Testcontainers · Docker Compose · Maven · Kafka *(planned)*

Schema changes go through Flyway migrations only (`ddl-auto: validate`), and `open-in-view` is disabled.

## Run locally

```bash
docker compose up -d      # PostgreSQL 17 on localhost:5432
./mvnw spring-boot:run
```

Database settings can be overridden with `DB_URL`, `DB_USER` and `DB_PASSWORD`.

## Tests

```bash
./mvnw verify             # starts PostgreSQL in Testcontainers, Docker required
```

## Author

Evgeniy Voloshchik · Java Backend Developer · [yujin.click](https://yujin.click/en/) · [Telegram](https://t.me/yjimq)
