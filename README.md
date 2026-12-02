# JournalFlow

A distraction-free, privacy-first journaling web application built with **Java 21, Spring Boot 4, MongoDB, and React 18**, featuring a "Warm Archival Paper" editorial UI and user-triggered AI reflections.

> **Deployment Note:** Previously deployed on AWS EC2 (Docker) and Vercel. Currently configured for local execution via Docker Compose or Maven/Vite.

## Screenshots
![Dashboard Preview](./journalApp/frontend/public/Screenshots/JournalFlow-dashboard.png)
![Reflection Preview](./journalApp/frontend/public/Screenshots/JournalFlow-ai-reflection.png)
![Saved Reflections](./journalApp/frontend/public/Screenshots/JournalFlow-saved-ai-reflection.png)

## Tech Stack
- **Backend:** Java 21, Spring Boot 4, Spring Security (JWT), MongoDB, Maven
- **Frontend:** React 18, Vite, React Router, Axios
- **AI Provider:** Groq (`openai/gpt-oss-120b`) via an abstract `AiReflectionProvider`
- **DevOps & Testing:** Docker, Docker Compose, GitHub Actions, JUnit 5 / MockMvc, Vitest

## Key Engineering Highlights
- **Authentication & Authorization:** Stateless JWT security with fail-fast startup validation (requires a ≥64-byte `JWT_SECRET`). All journal and reflection endpoints derive the user ID strictly from Spring Security's `Authentication` context to prevent IDORs.
- **Privacy-First AI Reflections:** 
  - User-triggered only; requires explicit consent acknowledgment before sending text.
  - Stateless generation (`POST /api/reflections/generate`) returns an editable preview before saving (`POST /api/reflections`).
  - Strips account PII and enforces hard data-minimization caps (max 30 entries / 15,000 characters per request).
  - Maps AI provider errors and timeouts cleanly to HTTP `502` and `504`.
- **Rate Limiting:** Bounded, in-memory sliding-window rate limiter protecting `/api/v1/auth/*` (10 req/min per IP) and `/api/reflections/generate` (5 req/hour per user).

## Core API Endpoints
| Method | Endpoint | Description | Auth Required |
| :--- | :--- | :--- | :--- |
| `GET` | `/health-check` | Public health check endpoint | No |
| `POST` | `/api/v1/auth/register` | Register a new user | No |
| `POST` | `/api/v1/auth/login` | Authenticate and receive JWT | No |
| `GET` / `POST` / `PUT` / `DELETE` | `/api/v1/journals/**` | Scoped CRUD for journal entries | Yes |
| `POST` | `/api/reflections/generate` | Generate stateless AI reflection preview | Yes |
| `POST` / `GET` | `/api/reflections` | Save or list saved reflections | Yes |

## Running Locally

### 1. Environment Variables
Create a `.env` file in the root directory (or set these in your shell):
```env
MONGO_URI=mongodb://localhost:27017/journalflow
JWT_SECRET=your_64_byte_or_longer_random_secret_here
APP_CORS_ALLOWED_ORIGINS=http://localhost:5173
AI_API_KEY=your_groq_api_key_here
AI_MODEL=openai/gpt-oss-120b

### 2. Run with Docker Compose
docker compose up --build

#### 3. Run Manually (Backend + Frontend)
cd backend
mvn spring-boot:run

### Frontend
cd frontend
npm install
npm run dev

### Run Tests
# Backend unit & integration tests (uses mocked AiReflectionProvider)
mvn test

# Frontend build & component tests
npm run build
npm test

