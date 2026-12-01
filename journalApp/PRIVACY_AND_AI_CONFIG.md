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

## Data sent to the provider

Generation is explicit and requires the user to accept the privacy disclosure in the UI. Only the authenticated user's entries whose journal dates fall within the selected inclusive date range are considered. For each selected entry, the provider receives its date, title, and text. User IDs, account details, and unrelated entries are not sent.

Generation rejects empty ranges, more than 30 entries, or more than 15,000 combined title/content characters. The application does not log journal text or provider request/response bodies. Provider terms and retention policies are controlled by the configured provider; do not send entries unless the user has accepted the disclosure.

The generated summary, themes, and prompts are returned as an editable preview. They are not persisted until the user chooses **Save reflection**. Saved reflections are stored in MongoDB with the authenticated user's ID and UTC creation time. They can be revisited on the `/reflections` page; `GET /api/reflections` returns only the authenticated user's saved reflections, newest first, with pagination (10 by default, up to 50 per page).
