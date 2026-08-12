# PayShield Realtime Platform

## Objetivo del proyecto

Demostrar transferencias financieras auditables con ledger de doble entrada,
decisiones de riesgo en tiempo real y procesamiento idempotente sobre Java 21,
Spring Boot y Kafka Streams. La consola React expone señales, conciliación y
operaciones retenidas sin utilizar datos financieros reales.

## Evidencia visual

![Consola de riesgo PayShield](docs/screenshots/dashboard-desktop.png)

| Arquitectura | Flujo funcional | GitFlow |
|---|---|---|
| ![Arquitectura](diagrams/rendered/architecture.svg) | ![Flujo](diagrams/rendered/flow.svg) | ![GitFlow](diagrams/rendered/gitflow.svg) |

Disponible también la [vista móvil](docs/screenshots/dashboard-mobile.png).

## Consola web

```bash
cd frontend
npm ci
npm run dev
```

La consola usa `http://localhost:5174` y Vite enruta la API hacia
`http://localhost:8090`. Identifica expresamente el modo demostración cuando
el backend está apagado.

Java 21 and Spring Boot 4 platform for double-entry transfers and real-time
risk decisions with Kafka Streams.

## MVP scope

- Idempotent transfer API and account balance API.
- PostgreSQL double-entry ledger with pessimistic account locking.
- Transactional outbox for booked transfers.
- Kafka Streams risk topology with deterministic decision rules.
- Idempotent risk-result consumer and auditable transfer states.
- Flyway, Testcontainers, Actuator, Prometheus and Docker Compose.

## Run

```bash
docker compose up -d
./gradlew bootRun
```

The API listens on `8090`. Run all checks with `./gradlew clean test`.

## API flow

Create both accounts with `PUT /api/v1/accounts/{accountId}`, then submit a
transfer with `POST /api/v1/transfers` and an `Idempotency-Key` header. The
initial state is `PENDING_RISK`; Kafka Streams changes it to `APPROVED` or
`HELD`. Amounts greater than or equal to `5000.00` are held for review.

Each transfer writes one negative and one positive ledger entry. A deferred
PostgreSQL constraint trigger rejects the transaction if their sum is not zero.

## GitFlow

- `main`: verified releases.
- `develop`: integration branch.
- `feature/*`: isolated increments.
- `release/*`: version stabilization.
