# Reviewly — AI code review

Reviewly is a local-first code review workspace with a Spring Boot API and a Next.js web app. Paste code or open a local source file, choose a review focus, and get structured findings with severity, line hints, explanations, and suggested fixes. It does not use a database or store code on the server: the browser reads local files, and source is sent to Groq only when you start a review. Groq credentials stay in the backend environment.

## Requirements

- Java 17+
- Node.js 20.9+
- A Groq API key for AI reviews
- A unique workspace password of at least 16 characters

## Run locally

1. Configure the API key in the shell where the backend will run:

   ```sh
   export GROQ_API_KEY="your-new-groq-api-key"
   export APP_ACCESS_PASSWORD="choose-a-unique-password-of-at-least-16-characters"
   ```

   The default model is `openai/gpt-oss-120b`. Optionally set `GROQ_CHAT_MODEL` or `GROQ_BASE_URL`. Never put API keys in source files or `NEXT_PUBLIC_*` variables.

2. Start the Spring Boot API from the repository root:

   ```sh
   bash ./mvnw spring-boot:run
   ```

   The API listens on `http://localhost:9090`. It runs without a database.

3. Start the web app in another terminal:

   ```sh
   cd frontend
   npm install
   npm run dev
   ```

   Open `http://localhost:3000`. To use another API origin, set `NEXT_PUBLIC_API_URL` in `frontend/.env.local` and set `FRONTEND_ORIGIN` for the backend.

## Deploy to Render (free)

The root `render.yaml` deploys a single free Docker web service. The Docker image builds the Next.js app as static files and serves them from Spring Boot alongside the API, so no separate frontend service or database is required.

1. Push this repository to GitHub and create a Render **Blueprint** from it.
2. In Render, set the requested `GROQ_API_KEY` and `APP_ACCESS_PASSWORD` environment variables. Use a newly rotated Groq key and a strong, unique password; do not commit either value.
3. Deploy the Blueprint. Render uses `/api/health` for health checks and automatically deploys later pushes to the configured branch.

The free web service may sleep when idle and cold-start on the next visit. Sessions are held in memory, so a service restart or sleep may require signing in again.

The shared password protects the review API with an HTTP-only session cookie that expires after 12 hours. Render asks you to provide `APP_ACCESS_PASSWORD` as a secret environment variable; do not put it in `render.yaml`, `.env` files committed to Git, or frontend variables.

## API

- `GET /api/health` — API and Groq-configuration status.
- `POST /api/reviews` — structured AI review. JSON request: `{"code":"...","language":"Java","focus":"balanced review"}`. Source is limited to 40,000 characters.

## Verify

```sh
bash ./mvnw test
cd frontend && npm run build
```

The review endpoint requires a valid Groq key and network access to the configured Groq API. The rest of the app can start without that key.

This is a single-user workspace protected by a shared password, not a full identity provider. No per-IP request rate limiting is configured; use a long, unique password, and add per-user authentication and rate limits before adapting it for broader public or multi-user use.
