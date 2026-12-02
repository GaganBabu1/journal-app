# AI Reflection: Privacy and Configuration

## Configuration

The reflection provider uses an OpenAI-compatible chat-completions API. Configure these environment variables for the backend:

| Variable | Purpose | Default |
| --- | --- | --- |
| `AI_BASE_URL` | Provider API base URL | `https://api.openai.com/v1` |
| `AI_API_KEY` | Provider API key | Empty; generation fails until configured |
| `AI_MODEL` | Model identifier accepted by the provider | `gpt-4o-mini` |
| `AI_TIMEOUT` | Connect and response timeout | `15s` |

The backend maps these variables to `ai.reflection.*` properties in `application.properties`. Never commit an API key to source control. Restart the backend after changing environment variables.

The backend also requires `JWT_SECRET` to be set to a unique secret of at least 64 UTF-8 bytes; startup fails if it is missing or too short. Set `APP_CORS_ALLOWED_ORIGINS` to a comma-separated list of exact frontend origins. Rate limits default to 10 authentication requests per IP per minute and 5 reflection generations per authenticated user per hour. Their settings can be changed with `AUTH_RATE_LIMIT_REQUESTS`, `AUTH_RATE_LIMIT_WINDOW`, `REFLECTION_RATE_LIMIT_REQUESTS`, and `REFLECTION_RATE_LIMIT_WINDOW`. The in-memory limiter defaults to 10,000 tracked keys, enforces a 20,000-key maximum, and is per application instance. Only set `APP_RATE_LIMIT_TRUSTED_PROXIES` to exact proxy IP addresses when requests actually arrive through those trusted proxies; otherwise forwarded headers are ignored.

## Data sent to the provider

Generation is explicit and requires the user to accept the privacy disclosure in the UI. Only the authenticated user's entries whose journal dates fall within the selected inclusive date range are considered. For each selected entry, the provider receives its date, title, and text. User IDs, account details, and unrelated entries are not sent.

Generation rejects empty ranges, more than 30 entries, or more than 15,000 combined title/content characters. The application does not log journal text or provider request/response bodies. Provider terms and retention policies are controlled by the configured provider; do not send entries unless the user has accepted the disclosure.

The generated summary, themes, and prompts are returned as an editable preview. They are not persisted until the user chooses **Save reflection**. Saved reflections are stored in MongoDB with the authenticated user's ID and UTC creation time. They can be revisited on the `/reflections` page; `GET /api/reflections` returns only the authenticated user's saved reflections, newest first, with pagination (10 by default, up to 50 per page).
