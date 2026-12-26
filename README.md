\# Meeting Summary Agent (Microservices + Apache Kafka + Google Gemini)



An event-driven, full-stack microservices platform that ingests meeting transcripts (`TXT`, `PDF`, `DOCX`) or manual notes, generates structured AI summaries asynchronously via \*\*Apache Kafka\*\* and \*\*Google Gemini (Spring AI)\*\*, tracks team action items, exports PDF reports, and displays real-time workspace analytics.



\---



\## Architecture



```mermaid

flowchart LR

&#x20;   UI\["React + Vite UI (5173)"] --> GW\["API Gateway (8083)<br/>JWT Validation, CORS, X-Correlation-ID"]

&#x20;   GW --> AUTH\["Auth Service (8082)<br/>JWT + Refresh Token Rotation"]

&#x20;   GW --> CORE\["Meeting Core Service (8080)<br/>CRUD, TXT/PDF/DOCX, PDFBox, Action Items"]

&#x20;   AUTH --> DB1\[("MySQL: meetingAuth\_db<br/>(Flyway)")]

&#x20;   CORE --> DB2\[("MySQL: meetingSummary\_db<br/>(Flyway + Composite Indexes)")]

&#x20;   CORE -- "meeting.summary.requested" --> KAFKA\[\["Apache Kafka (KRaft :9092)"]]

&#x20;   KAFKA --> AI\["AI Worker Service (8081)<br/>Spring AI Gemini + @RetryableTopic + DLT"]

&#x20;   AI -- "meeting.summary.completed / failed" --> KAFKA

&#x20;   KAFKA --> CORE

&#x20;   AI --> GEMINI(("Google Gemini API"))

```



\### Why This Architecture?

\- \*\*Async Kafka Decoupling:\*\* LLM calls take several seconds and face external rate limits. `POST /api/summaries/generate/{meetingId}` immediately saves a `PENDING` job, publishes `SummaryRequestedEvent` via `TransactionSynchronization.afterCommit()`, and returns \*\*`202 Accepted`\*\* without blocking HTTP threads or holding database connections open.

\- \*\*Fault Tolerance:\*\* `meeting-ai-service` uses Spring Kafka \*\*`@RetryableTopic`\*\* (3 non-blocking exponential backoff retries) and a \*\*Dead Letter Topic (DLT)\*\* that notifies `meeting-summary-agent` via `meeting.summary.failed`.

\- \*\*Idempotency \& Data Safety:\*\* Consumers deduplicate by `eventId`, all repository queries are strictly scoped by `userId`, Hibernate N+1 queries are eliminated with `@EntityGraph`, and refresh tokens are stored as \*\*SHA-256 hashes\*\* with rotation + reuse detection.



\---



\## Tech Stack



| Layer | Technologies |

| :--- | :--- |

| \*\*Backend\*\* | Java 17, Spring Boot 4.1, Spring Cloud Gateway, Spring Security (JWT + Refresh Rotation), Spring Data JPA |

| \*\*Messaging\*\* | Apache Kafka 3.9 (KRaft mode — no ZooKeeper), Spring Kafka 4 (`@RetryableTopic`, DLT), Kafka UI |

| \*\*AI\*\* | Spring AI 2.0, Google Gemini (`Structured Output` `.entity(...)`) |

| \*\*Database\*\* | MySQL 8, Flyway Migrations (`ddl-auto=validate`), Composite Indexes |

| \*\*Document Processing\*\* | Apache PDFBox 3.0 (PDF extract \& export), Apache POI 5.4 (DOCX extract) |

| \*\*Frontend\*\* | React 19, Vite, React Router 7, Axios (silent refresh interceptor) |

| \*\*Infra \& Docs\*\* | Docker Compose, OpenAPI / Swagger UI (SpringDoc 3.2), Spring Boot Actuator |



\---



\## Services \& API Overview (20 REST APIs)



| Service | Port | Key Endpoints |

| :--- | :---: | :--- |

| \*\*api-gateway\*\* | `8083` | Single entry point, CORS, JWT verification, `X-Correlation-ID` propagation |

| \*\*meeting-auth-service\*\* | `8082` | `POST /auth/register`, `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `GET /auth/me` |

| \*\*meeting-summary-agent\*\* | `8080` | `POST/GET/DELETE /api/meetings`, `POST /api/meetings/upload`, `GET /api/meetings/{id}/download`, `POST /api/summaries/generate/{meetingId}`, `GET /api/summaries/meeting/{meetingId}`, `GET /api/summaries/history`, `GET /api/summaries/download/{summaryId}`, `GET/POST/PATCH/DELETE /api/action-items`, `GET /api/dashboard/statistics` |

| \*\*meeting-ai-service\*\* | `8081` | Kafka consumer (`meeting.summary.requested`) + internal `POST /api/ai/summary` (`X-Internal-Api-Key`) |



\---



\## Local Setup



\### Prerequisites

\- Java 17+, Maven 3.9+, Node.js 20+, MySQL 8+, Docker Desktop

\- Google Gemini API Key (`GEMINI\_API\_KEY` environment variable)



\### 1. Create MySQL Databases

```sql

CREATE DATABASE IF NOT EXISTS meetingAuth\_db;

CREATE DATABASE IF NOT EXISTS meetingSummary\_db;

```



\### 2. Start Apache Kafka (KRaft) \& Kafka UI

```bash

docker compose up -d

```

\- Kafka Broker: `localhost:9092`

\- Kafka UI: `http://localhost:8090`



\### 3. Configure Environment Variables (Optional Overrides)

```bash

export DB\_USERNAME=root

export DB\_PASSWORD=your\_mysql\_password

export JWT\_SECRET=your-32-byte-minimum-secret-key-here

export GEMINI\_API\_KEY=your\_google\_gemini\_api\_key

```



\### 4. Start the 4 Microservices (4 Terminals)

```bash

cd meeting-auth-service \&\& mvn spring-boot:run

cd meeting-ai-service \&\& mvn spring-boot:run

cd meeting-summary-agent \&\& mvn spring-boot:run

cd api-gateway \&\& mvn spring-boot:run

```



\### 5. Start the Frontend

```bash

cd frontend

npm install

npm run dev

```

Open \*\*`http://localhost:5173`\*\*



\---



\## Health Checks \& Swagger Docs

\- Gateway Health: `http://localhost:8083/actuator/health`

\- Auth Swagger UI: `http://localhost:8082/swagger-ui/index.html`

\- Core Swagger UI: `http://localhost:8080/swagger-ui/index.html`

\- Kafka UI: `http://localhost:8090`

