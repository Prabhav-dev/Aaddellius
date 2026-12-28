# Aaddellius

A Spring Boot 3 + Thymeleaf web application featuring a backend-proxied Gemini AI chatbot, a validated demo text-to-image generator, and user profile management.

## Features

- **AI Chatbot (`/chatbot`, `POST /api/chatbot/send`)**:
  - Proxies prompts through `ChatbotService` on the backend so API keys never leave the server.
  - Falls back to a clear demo response when `AI_SERVICE_API_KEY` is not set.
  - Sanitizes Markdown in the browser before rendering.
- **Image Generator (`/image-generator`, `POST /api/imagegen/generate`)**:
  - Validates `prompt` (3–500 chars), `size` (`256x256`, `512x512`, `1024x1024`), and `numberOfImages` (1–4).
  - Generates clearly labeled local SVG demo previews (`demoMode: true`).
- **User Profiles (`/profile/create`, `/profile/save`, `/profile/view`)**:
  - Server-side Bean Validation (`@NotBlank`, `@Email`, `@Size`) and JPA persistence.
  - Uses an in-memory H2 database by default for local development and tests, with MySQL and PostgreSQL drivers included for production.
- **Security**:
  - Spring Security with CSRF protection on HTML forms and standard browser security headers (`X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`).

## Prerequisites

- **Java 21** (JDK 21)
- No global Maven installation required — the repository includes the Maven Wrapper (`./mvnw` / `mvnw.cmd`).

## Local Setup

1. Clone the repository:
   ```bash
   git clone https://github.com/Prabhav-dev/Aaddellius.git
   cd Aaddellius
   ```

2. (Optional) Set your Gemini API key to enable live chatbot responses:
   ```bash
   # Linux / macOS
   export AI_SERVICE_API_KEY="your-gemini-api-key"

   # Windows PowerShell
   $env:AI_SERVICE_API_KEY="your-gemini-api-key"
   ```
   Without `AI_SERVICE_API_KEY`, the chatbot runs in demo mode.

3. Run the application:
   ```bash
   # Linux / macOS
   ./mvnw spring-boot:run

   # Windows
   .\mvnw.cmd spring-boot:run
   ```

4. Open `http://localhost:8080` in your browser.

## Running Tests

```bash
# Linux / macOS
./mvnw test

# Windows
.\mvnw.cmd test
```

## Environment Variables

| Variable | Default | Description |
| --- | --- | --- |
| `PORT` | `8080` | HTTP server port |
| `AI_SERVICE_API_KEY` | *(empty)* | Google Gemini API key (server-side only) |
| `AI_GEMINI_MODEL` | `gemini-2.5-flash` | Gemini text/chat model ID |
| `AI_GEMINI_IMAGE_MODEL` | `gemini-2.5-flash-image` | Gemini image generation model ID |
| `AI_IMAGE_RATE_LIMIT_MAX` | `10` | Max live image requests per session window |
| `SPRING_DATASOURCE_URL` | `jdbc:h2:mem:aaddellius;DB_CLOSE_DELAY=-1` | JDBC URL (e.g. `jdbc:postgresql://host:5432/db` on Render) |
| `SPRING_DATASOURCE_USERNAME` | `sa` | Database username (also supports `MYSQL_USERNAME`) |
| `SPRING_DATASOURCE_PASSWORD` | *(empty)* | Database password (also supports `MYSQL_PASSWORD`) |
| `SPRING_DATASOURCE_DRIVER_CLASS_NAME` | `org.h2.Driver` | JDBC driver class |

## Deploying to Render

This repository includes a multi-stage `Dockerfile` (Java 21) and a `render.yaml` Blueprint.

1. Push the repository to GitHub.
2. In the [Render Dashboard](https://dashboard.render.com/), choose **New + -> Blueprint** and select this repository.
3. Render will build the Docker image using `Dockerfile` and bind to `PORT`.
4. Add `AI_SERVICE_API_KEY` in Render's **Environment** settings.
5. To persist entrepreneur profiles and map pins across deploys, create a PostgreSQL (or MySQL) database in Render and set `SPRING_DATASOURCE_URL` (e.g. `jdbc:postgresql://<host>:5432/<db>`), `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, and `SPRING_DATASOURCE_DRIVER_CLASS_NAME` (`org.postgresql.Driver` or `com.mysql.cj.jdbc.Driver`).
