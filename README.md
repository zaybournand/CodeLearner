# 🧠 Learn2Code: A Comprehensive Learning Platform

Learn2Code is a full-stack web application designed to help users learn and practice programming languages from beginner to expert. Users can chat in language-specific channels, explore and rate curated documentation, follow personalized learning roadmaps, and track progress through a clear dashboard. It makes coding education interactive, social, and progress-driven.

## 🚀 Features

- **User Authentication**: Secure login and registration system using Spring Security.
- **Dashboard**: Personalized dashboard for users to track their progress.
- **Chat Functionality**: Engage in real-time discussions with other users on specific topics.
- **Resource Management**: Users can view and rate programming resources (e.g., tutorials, videos, articles) provided by the admin. Documents are ranked from best to worst based on user ratings.
- **Roadmap Planning**: Step-by-step learning roadmaps to master your language.

## 🛠️ Tech Stack

- **Frontend**: Next.js, React, TypeScript
- **Backend**: Spring Boot, Java
- **Database**: PostgreSQL
- **Authentication**: Spring Security
- **Real-time Communication**: WebSockets
- **Build Tool**: Maven
- **Package Manager**: npm

## 📦 Installation

To get started with Learn2Code, follow these steps:

1. Clone the repository: `git clone https://github.com/learn2code/learn2code.git`
2. Install dependencies: `npm install` (for frontend) and `mvn install` (for backend)
3. Start the frontend: `npm run dev`
4. Start the backend: `mvn spring-boot:run`

## 💻 Usage

1. Access the platform: `http://localhost:3000` (for frontend) and `http://localhost:8080` (for backend)
2. Register a new user: Fill out the registration form and submit
3. Login: Enter your credentials and submit
4. Explore language-specific chats, view and rate documentation, follow roadmaps, and track your progress.

## 📬 Contact

📧 zaybournand@gmail.com

## Project organization and verification

Backend code is grouped by feature under `backend/src/main/java/com/learn2code/backend`.
Controllers validate request DTOs and delegate to services; repositories own persistence.
`auth/service/CurrentUser` resolves the signed-in account, and `common/config` enforces HTTP and STOMP permissions.

Frontend routes live in `frontend/app`. Shared HTTP and domain types live in `frontend/lib`,
with reusable UI and access gates in `frontend/components`. Always use `lib/api` for backend
requests so session credentials and CSRF tokens are included.

Run checks without starting either application:

```sh
cd backend
./mvnw test
cd ../frontend
npm run typecheck
npm test
npm run lint
```

The backend tests use mocked persistence and do not require PostgreSQL or RabbitMQ.
Frontend API tests use mock HTTP adapters and do not open a server.
The separate k6 load scripts require a running test environment and disposable accounts;
set `BASE_URL`, `TEST_EMAIL`, `TEST_PASSWORD`, and optionally `FRONTEND_ORIGIN` before running them.

### Configuration and sessions

- Frontend: `NEXT_PUBLIC_API_URL` (defaults to `http://localhost:8080`).
- Backend: `APP_ALLOWED_ORIGINS` (comma-separated exact frontend origins).
- RabbitMQ STOMP: `APP_BROKER_HOST`, `APP_BROKER_PORT`, `APP_BROKER_USERNAME`, `APP_BROKER_PASSWORD`.
  Defaults are loopback, port 61613, and local development guest credentials.
- Database: Spring's `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`.
- For frontend/backend deployments on different sites over HTTPS, configure
  `SERVER_SERVLET_SESSION_COOKIE_SAME_SITE=none` and `SERVER_SERVLET_SESSION_COOKIE_SECURE=true`.
  Browser third-party cookie policies may still require a same-site deployment or reverse proxy.

`GET /api/v1/auth/me` is the source of truth for frontend authentication. Before a mutation,
fetch `GET /api/v1/auth/csrf` and send its token in the returned header name, retaining session cookies.
Login rotates the session ID; logout invalidates the session.

New registrations always receive `USER`. Existing administrators keep their database role,
but should sign out and back in after this update to refresh their session authorities.
Administrator access must be assigned through trusted database administration, never by a
registration email or browser storage. `/admin` now loads, creates, edits, and deletes roadmap
steps; deleting a step also removes its saved progress.

## Reliable chat and progress requests

Chat submission is now `POST /api/v1/chat` over HTTP; WebSocket/STOMP is subscription-only.
Send a UUID in `Idempotency-Key` and a body such as `{"topic":"react","message":"Hello"}`.
Progress is `PUT /api/v1/roadmaps/{stepId}/progress` with the same header and
`{"completed":true}` (or false). The old toggle endpoint is removed.

The frontend saves the request ID and immutable payload in browser localStorage **before** sending.
A timeout leaves a visible pending request. The retry button sends the same ID, including after a
page reload. A confirmed response removes the pending request. Pending records are separated by
account and subject. Clearing browser storage loses this recovery information.

For these two endpoints, the server stores the authenticated account, UUID, payload fingerprint,
and serialized response in the same PostgreSQL transaction as the business change. Concurrent
requests with the same ID serialize through the database primary key. A repeated successful request
returns its original result; different content with the same ID returns HTTP 409. Failed transactions
leave no committed request record, so a retry can execute. Replaying an old progress request does
not reapply it over a newer update. This guarantee is scoped to chat creation and progress updates;
other existing API mutations have not been given request-ID deduplication.

### Delivery pipeline

A chat transaction also inserts an event in `outbox_events`. A scheduled worker publishes it to
`codelearner.events` using persistent AMQP messages, mandatory routing, and publisher confirms.
Only a confirmed, routed publication is marked published. Uncertain/failed publications remain in
PostgreSQL, with exponential backoff capped at five minutes. Restarting the application resumes them.
Workers use `FOR UPDATE SKIP LOCKED` so multiple instances can drain the outbox safely.

`codelearner.chat.delivery` is a durable **quorum queue**. Its transactional consumer records event IDs
in `consumed_events` and publishes to the existing STOMP `amq.topic` exchange with a publisher
confirmation. It acknowledges the input only after the listener transaction commits. Redeliveries
of committed event IDs are ignored. Processing failures retry five times, then dead-letter to
`codelearner.chat.delivery.dead` using quorum at-least-once dead lettering. Monitor this queue and
redrive failed events to `codelearner.events` with routing key `chat.created`, preserving message ID,
body, and headers after fixing the cause.

A crash between a live broadcast and the consumer commit can broadcast twice; clients deduplicate
by the saved chat ID. Live subscriptions are not offline mailboxes: the client reloads PostgreSQL
history on reconnection. A successful HTTP response means **saved**, not delivered to every viewer.
There is no claim of exactly-once network delivery.

### Deployment and checks

Use PostgreSQL and RabbitMQ with quorum queue support (integration tests use PostgreSQL 16 and RabbitMQ 3-management).
Enable the `rabbitmq_stomp` plugin. AMQP uses `APP_BROKER_AMQP_PORT` (default 5672), while the STOMP
relay uses `APP_BROKER_PORT` (default 61613). Both share `APP_BROKER_HOST`, `APP_BROKER_USERNAME`,
`APP_BROKER_PASSWORD`, and `APP_BROKER_VIRTUAL_HOST` (default `/`). Use a dedicated broker account
with access to the configured exchanges and queues in production. A production quorum queue needs
an appropriately sized RabbitMQ cluster to tolerate node loss; one local node only tests restarts.

Startup applies the additive, repeatable `backend/src/main/resources/reliability-schema.sql` script.
The application database account therefore needs permission to create those tables and index.
Request results and consumed-event IDs are deliberately retained: deleting them ends the corresponding
retry/deduplication guarantee. Plan retention and archival together with a documented retry window
before adding automated cleanup. Monitor pending outbox count, oldest pending event, and dead-letter
queue depth. Outbox retries are logged using event ID without message content.

Run the isolated database/broker regression suite with Docker running:

```sh
cd backend
./mvnw test -Dtest=Learn2codeApplicationTests,StompAuthorizationTests,ReliabilityIT
```

The integration suite uses disposable containers; it does not use the configured application database
or start the frontend. Ordinary `./mvnw test` runs the HTTP authorization tests without Docker.
Frontend `npm test` includes pending-request and API/CSRF tests without a web server.
