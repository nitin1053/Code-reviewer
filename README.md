# Reviewly — AI code review

Reviewly is a local-first code review workspace with a Spring Boot API and a Next.js web app. Paste code or open a local source file, choose a review focus, and get structured findings with severity, line hints, explanations, and suggested fixes. It does not use a database or store code on the server: the browser reads local files, and source is sent to Groq only when you start a review. Groq credentials stay in the backend environment.

## Requirements

- Java 17+
- Node.js 20.9+
- A Groq API key for AI reviews

## Run locally

1. Configure the API key in the shell where the backend will run:

   ```sh
   export GROQ_API_KEY="your-new-groq-api-key"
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
2. In Render, set the requested `GROQ_API_KEY` environment variable. Use a newly rotated key; do not commit it.
3. Deploy the Blueprint. Render uses `/api/health` for health checks and automatically deploys later pushes to the configured branch.

The free web service may sleep when idle and cold-start on the next visit. No account or password is required: the website automatically creates an anonymous visitor session in an HTTP-only cookie, which expires after 12 hours. After a restart or sleep, the site creates a replacement automatically.

## API

- `GET /api/health` — API and Groq-configuration status.
- `GET /api/session` — creates or resumes an anonymous visitor session.
- `POST /api/reviews` — structured AI review. JSON request: `{"code":"...","language":"Java","focus":"balanced review"}`. Source is limited to 40,000 characters.

## Verify

```sh
bash ./mvnw test
cd frontend && npm run build
```

The review endpoint requires a valid Groq key and network access to the configured Groq API. The rest of the app can start without that key.

The app is public: anyone with the URL can submit code for review using the Groq key configured on the server. Visitors share your Groq account quota and limits. No per-IP rate limiting is configured, so monitor Groq usage and rotate the key if it is exposed.
