<p align="center">
  <img src="docs/screenshots/dashboard-desktop.png" alt="Consola de riesgo de PayShield" width="820">
</p>

<h1 align="center">PayShield Realtime Platform</h1>

<p align="center"><i>Transferencias auditables, ledger de doble entrada y
decisiones de riesgo en streaming sin perder idempotencia.</i></p>

<p align="center">
  <a href="https://github.com/danielyatacoblas/payshield-realtime-platform/actions/workflows/ci.yml"><img src="https://github.com/danielyatacoblas/payshield-realtime-platform/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"></a>
  <img src="https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot 4.1">
  <img src="https://img.shields.io/badge/Kafka_Streams-riesgo-231F20?logo=apachekafka&logoColor=white" alt="Kafka Streams">
  <img src="https://img.shields.io/badge/PostgreSQL-ledger-4169E1?logo=postgresql&logoColor=white" alt="PostgreSQL">
  <img src="https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black" alt="React 19">
  <img src="https://img.shields.io/badge/pruebas-4_aprobadas-2EAD33" alt="4 pruebas">
  <a href="LICENSE"><img src="https://img.shields.io/badge/licencia-MIT-blue" alt="MIT"></a>
</p>

---

## Qué es

Una transferencia no consiste en restar de una cuenta y sumar en otra. Debe
evitar duplicados, conservar un rastro contable balanceado y tomar una decisión
de riesgo sin bloquear indefinidamente la operación.

**PayShield implementa ese recorrido de extremo a extremo.** La API registra
una solicitud idempotente, PostgreSQL protege los saldos con bloqueo pesimista,
el ledger exige que débitos y créditos sumen cero y Kafka Streams clasifica la
operación como aprobada o retenida para revisión.

---

## Probarlo sin credenciales

La consola puede revisarse sin levantar el backend ni usar información
financiera real:

```bash
git clone https://github.com/danielyatacoblas/payshield-realtime-platform.git
cd payshield-realtime-platform/frontend
npm ci
npm run dev
```

Abrir `http://localhost:5174`. La UI muestra datos sintéticos y marca
`Modo demostración` mientras `http://localhost:8090` no responda.

---

## Funcionalidades

1. Alta y consulta de cuentas con saldo disponible.
2. Transferencia idempotente mediante `Idempotency-Key`.
3. Ledger de doble entrada con una restricción diferida que exige suma cero.
4. Bloqueo pesimista para impedir gasto concurrente del mismo saldo.
5. Transactional outbox para publicar transferencias confirmadas.
6. Topología Kafka Streams con reglas deterministas de riesgo.
7. Estados auditables `PENDING_RISK`, `APPROVED` y `HELD`.
8. Consumidor idempotente del resultado de riesgo.
9. Actuator, Prometheus, Flyway, Testcontainers y consola React.

---

## Capturas

Cada pantalla se captura desde el mismo build en los temas claro y oscuro.
Todas las cuentas, importes y señales visibles son ficticias.

| Pantalla | Claro | Oscuro |
|---|---|---|
| Risk overview | ![Risk overview claro](docs/screenshots/01-risk-overview-light.png) | ![Risk overview oscuro](docs/screenshots/01-risk-overview-dark.png) |
| Transferencias | ![Transferencias claro](docs/screenshots/02-transferencias-light.png) | ![Transferencias oscuro](docs/screenshots/02-transferencias-dark.png) |
| Ledger | ![Ledger claro](docs/screenshots/03-ledger-light.png) | ![Ledger oscuro](docs/screenshots/03-ledger-dark.png) |
| Aprobaciones | ![Aprobaciones claro](docs/screenshots/04-aprobaciones-light.png) | ![Aprobaciones oscuro](docs/screenshots/04-aprobaciones-dark.png) |
| Conciliación | ![Conciliación claro](docs/screenshots/05-conciliacion-light.png) | ![Conciliación oscuro](docs/screenshots/05-conciliacion-dark.png) |

<p align="center"><img src="docs/screenshots/dashboard-mobile.png" alt="PayShield móvil" width="230"></p>

---

## Arquitectura

<p align="center">
  <img src="diagrams/rendered/architecture.svg" alt="Arquitectura PayShield" width="820">
</p>

### Recorrido de una transferencia

<p align="center">
  <img src="diagrams/rendered/flow.svg" alt="Flujo de transferencia" width="820">
</p>

Los diagramas se regeneran con `pwsh scripts/render-diagrams.ps1`.

---

## Decisiones de diseño

- **El ledger es la fuente contable**, no un saldo modificado sin historial.
- **Débito y crédito se escriben juntos** y PostgreSQL rechaza un asiento
  desbalanceado al finalizar la transacción.
- **El riesgo es asíncrono:** reservar primero evita afirmar aprobación antes
  de que la topología termine.
- **Idempotencia en entrada y salida:** reintentar HTTP o recibir nuevamente un
  evento no multiplica efectos.
- **Reglas deterministas:** una transferencia de `5000.00` o más queda
  retenida, por lo que el escenario es reproducible en pruebas.

Más detalle en [la documentación técnica](docs/README.md).

---

## Ejecución completa

Requiere Java 21, Docker y Node.js 24.

```bash
docker compose up -d
./gradlew bootRun
```

La API escucha en `http://localhost:8090`.

```bash
curl -X PUT http://localhost:8090/api/v1/accounts/11111111-1111-1111-1111-111111111111 +  -H "Content-Type: application/json" -d '{"availableBalance":10000}'

curl -X PUT http://localhost:8090/api/v1/accounts/22222222-2222-2222-2222-222222222222 +  -H "Content-Type: application/json" -d '{"availableBalance":0}'

curl -X POST http://localhost:8090/api/v1/transfers +  -H "Content-Type: application/json" +  -H "Idempotency-Key: portfolio-transfer-001" +  -d '{"sourceAccountId":"11111111-1111-1111-1111-111111111111","destinationAccountId":"22222222-2222-2222-2222-222222222222","amount":250}'
```

---

## API

| Método | Ruta | Propósito |
|---|---|---|
| `PUT` | `/api/v1/accounts/{id}` | Crear o actualizar una cuenta |
| `GET` | `/api/v1/accounts/{id}` | Consultar saldo |
| `POST` | `/api/v1/transfers` | Registrar transferencia idempotente |
| `GET` | `/api/v1/transfers/{id}` | Consultar decisión y estado |
| `GET` | `/actuator/prometheus` | Métricas operativas |

---

## Pruebas y comandos

```bash
./gradlew clean test
cd frontend && npm ci && npm test && npm run build
```

| Comando | Qué hace |
|---|---|
| `docker compose up -d` | PostgreSQL y Kafka |
| `./gradlew bootRun` | API, outbox y topología de riesgo |
| `./gradlew clean test` | 2 pruebas Java |
| `npm test` | Componente y fallback sin backend |
| `pwsh scripts/verify.ps1` | Verificación integral |
| `pwsh scripts/render-diagrams.ps1` | Regenera SVG y PNG |

---

## Stack

| Capa | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 4.1 |
| Streaming | Apache Kafka, Kafka Streams |
| Datos | PostgreSQL, JPA, Flyway |
| Patrón | Double-entry ledger, outbox, idempotencia |
| Observabilidad | Actuator, Prometheus |
| Frontend | React 19, TypeScript 7, Vite 8 |
| Pruebas | JUnit, Testcontainers, Vitest |

---

## Flujo de trabajo con Git

Este diagrama reproduce el historial real hasta `v0.3.0`: ramas de trabajo,
merges `--no-ff`, hotfix, releases, tags y merges de retorno.

<p align="center">
  <img src="diagrams/rendered/gitflow.svg" alt="GitFlow PayShield" width="760">
</p>

| Rama | Uso |
|---|---|
| `main` | Releases etiquetadas y demostrables |
| `develop` | Integración y CI antes de publicar |
| `feature/*` | Capacidades nuevas; luego `merge --no-ff` |
| `docs/*` | Documentación, diagramas y capturas |
| `fix/*` / `hotfix/*` | Correcciones normales o urgentes |
| `release/*` | Estabilización, tag y merge de retorno |

El historial usa merges `--no-ff`, tags y Conventional Commits.

---

## Estructura

```text
payshield-realtime-platform/
├── src/main/java/              # Dominio, aplicación, Kafka y API
├── src/main/resources/         # Configuración y migraciones Flyway
├── src/test/                   # Riesgo e integración PostgreSQL
├── frontend/                   # Consola React
├── docs/adr/                   # Decisiones de ledger y streaming
├── docs/screenshots/           # Evidencia visual
├── diagrams/                   # Mermaid, SVG y PNG
├── scripts/                    # Verificación y render
├── compose.yaml                # PostgreSQL y Kafka
└── .github/workflows/ci.yml    # CI Java + frontend
```

---

## Autor

[Daniel Yataco Blas](https://github.com/danielyatacoblas) — autor principal
del diseño, implementación, pruebas y documentación.

## Licencia

[MIT](LICENSE) · Daniel Yataco Blas
