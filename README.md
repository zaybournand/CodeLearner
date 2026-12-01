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
