# Finance Tracker

A personal finance ledger for recording income and expenses, organizing
transactions into categories, setting monthly budgets, and reviewing spending.
The application has a React web client, a Spring Boot REST API, and PostgreSQL
storage.

## Features

- Email/password registration with email verification, login, and Google OAuth2.
- JWT bearer authentication, refresh-token rotation, and logout.
- Account settings to update first and last name or change a local account's
  password. Email addresses are read-only; Google account passwords are managed
  by Google.
- Create, edit, list, and delete income and expense transactions.
- Create, edit, and delete categories. Category names are unique per user and
  transaction type; a category in use cannot be deleted.
- Create, edit, and delete monthly budgets for expense categories.
- Dashboard with monthly income, expenses and balance, spending by category,
  six-month income/expense trend, budget progress, and recent transactions.
- Light and dark themes, with the selected theme saved in browser storage.
- Responsive navigation and layouts for desktop and mobile.

## Technology

| Area | Stack |
| --- | --- |
| Frontend | React 19, TypeScript, Vite 8, React Router, Zustand |
| UI and charts | CSS, Tailwind CSS 3, Lucide React, Recharts |
| Backend | Java 17, Spring Boot 4.1.0-RC1, Spring MVC, Spring Security |
| Persistence | Spring Data JPA, Hibernate, PostgreSQL |
| Authentication | JWT (JJWT), BCrypt, Google OAuth2 |
| Email | Spring Mail, Thymeleaf templates |
| Tests | JUnit 5, Mockito, Spring test support, H2 |
| Containers | Dockerfiles, Docker Compose, Nginx |

## Application structure

```text
.
├── backend/
│   ├── src/main/java/com/financetracker/
│   │   ├── config/        # Security, JWT, OAuth2, application beans
│   │   ├── controller/    # REST endpoints
│   │   ├── dto/            # Request and response models
│   │   ├── exception/     # API exceptions and error responses
│   │   ├── model/         # JPA entities and enums
│   │   ├── repository/    # Spring Data repositories and statistics queries
│   │   └── service/       # Application and business logic
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── templates/email/
│   └── src/test/java/     # Unit and context tests
├── frontend/
│   ├── src/
│   │   ├── app/           # React Router configuration
│   │   ├── components/    # Shared layout and UI components
│   │   ├── features/      # Auth, dashboard, transactions, budgets, etc.
│   │   ├── lib/           # Axios client and interceptors
│   │   ├── routes/        # Public and protected route guards
│   │   ├── services/      # Transaction API service
│   │   └── types/         # Shared TypeScript types
│   └── nginx.conf         # Static hosting and backend reverse proxy
├── docker-compose.yml
└── .env.example
```

## Run the full application with Docker

Requirements: Docker Desktop (or Docker Engine) with Docker Compose.

1. From the repository root, create the Compose environment file:

   ```powershell
   Copy-Item .env.example .env
   notepad .env
   ```

2. Change `POSTGRES_PASSWORD` to a private password. Generate a Base64-encoded
   32-byte key for `JWT_SECRET_KEY` in PowerShell:

   ```powershell
   $bytes = New-Object byte[] 32
   [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
   [Convert]::ToBase64String($bytes)
   ```

   Paste the generated value into `.env`. Do not use the example database
   password or commit `.env` or real credentials.

3. Start the stack:

   ```powershell
   docker compose up --build
   ```

4. Open <http://localhost:5173>.

The Compose stack contains:

- **frontend** — Nginx serves the built React application and proxies `/api/`,
  `/oauth2/`, and `/login/oauth2/` to the backend.
- **backend** — Spring Boot REST API on the internal container port `8089`.
- **db** — PostgreSQL 16. The `postgres_data` named volume preserves database
  data across container restarts and `docker compose down`.

Useful commands:

```powershell
docker compose ps
docker compose logs -f backend
docker compose logs -f frontend
docker compose down
```

`docker compose down` keeps the database volume. Removing the volume deletes
stored data; do not use `docker compose down -v` unless you intend to reset the
database.

### Docker environment variables

Compose reads substitutions from the **root** `.env` file. A file under
`backend/` is not used for Compose substitutions.

| Variable | Required | Purpose |
| --- | --- | --- |
| `POSTGRES_PASSWORD` | Yes | PostgreSQL password; change the example value |
| `JWT_SECRET_KEY` | Yes | Base64-encoded signing key; use a random 32-byte value |
| `POSTGRES_DB` | No | Database name; defaults to `finance_tracker` |
| `POSTGRES_USER` | No | Database user; defaults to `finance_tracker` if omitted |
| `FRONTEND_URL` | No | Public frontend origin; defaults to `http://localhost:5173` |
| `FRONTEND_PORT` | No | Host port for the frontend; defaults to `5173` |
| `GOOGLE_CLIENT_ID` | For Google sign-in | Google OAuth client ID |
| `GOOGLE_CLIENT_SECRET` | For Google sign-in | Google OAuth client secret |
| `MAIL_HOST` | For email | SMTP host; defaults to `smtp.gmail.com` |
| `MAIL_PORT` | For email | SMTP port; defaults to `587` |
| `MAIL_USERNAME` | For email | SMTP account username |
| `MAIL_PASSWORD` | For email | SMTP account password or provider app password |

Google sign-in requires real Google OAuth credentials. In Google Cloud Console,
register this authorized redirect URI for the local Compose setup:

```text
http://localhost:5173/login/oauth2/code/google
```

Use the same host and port when opening the app and setting `FRONTEND_URL`.
For deployment, use the public HTTPS origin and register its corresponding
`/login/oauth2/code/google` callback URI.

Email delivery requires working SMTP credentials. If antivirus software
inspects SMTP TLS, configure a narrow exception for the SMTP connection or add
the antivirus vendor's verified public root CA to the Java trust store in the
backend image. Do not disable certificate validation.

### Build and restart after code changes

```powershell
docker compose up --build -d
docker compose ps
```

The backend health check uses Spring Boot's liveness endpoint. SMTP health
problems may still prevent email delivery, but do not by themselves make the
application container unhealthy.

## Local development without the full Compose stack

Local development needs PostgreSQL running on `localhost:5432` and a database
created for the application.

1. Set backend variables such as `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`,
   `JWT_SECRET_KEY`, `FRONTEND_URL`, and any OAuth/SMTP settings. The backend
   imports an optional `backend/.env` when launched from the repository root;
   alternatively, set the variables in your shell.
2. From the repository root, start Spring Boot:

   ```powershell
   .\backend\mvnw.cmd -f .\backend\pom.xml spring-boot:run
   ```

   The API listens on `http://localhost:8089` by default.
3. In a second terminal, start the frontend:

   ```powershell
   Set-Location .\frontend
   npm ci
   npm run dev
   ```

   Vite serves the frontend on `http://localhost:5173`. Its default API base is
   `http://localhost:8089`; set `VITE_API_URL` in the frontend environment if
   the API uses another origin. The backend CORS origin is configured with
   `FRONTEND_URL`.

## Frontend routes

| Route | Access | Page |
| --- | --- | --- |
| `/login` | Public | Sign in with email/password or Google |
| `/register` | Public | Create an account |
| `/oauth2/redirect` | OAuth callback | Exchange a one-time login code and finish Google sign-in |
| `/dashboard` | Protected | Monthly overview and charts |
| `/transactions` | Protected | Transaction list and management |
| `/budgets` | Protected | Monthly budget management |
| `/categories` | Protected | Income and expense category management |
| `/settings` | Protected | Profile and password settings |

Protected routes use the persisted client auth state. The Axios client attaches
the access token to requests, refreshes it after an eligible `401`, and clears
the session if refresh is refused.

## REST API

All API routes use the `/api/v1` prefix. Protected endpoints require:

```http
Authorization: Bearer <access-token>
```

### Authentication — `/api/v1/auth`

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| `POST` | `/register` | Public | Register and send an email verification link |
| `GET` | `/verify-email?token=...` | Public | Verify the address and redirect to the frontend login page |
| `POST` | `/resend-verification?email=...` | Public | Resend an email verification link |
| `POST` | `/login` | Public | Authenticate with email and password |
| `POST` | `/oauth2/exchange` | Public | Exchange a short-lived, single-use Google login code for JWTs |
| `POST` | `/refresh-token` | Public | Rotate a refresh token |
| `POST` | `/forgot-password` | Public | Request a password reset email |
| `POST` | `/reset-password` | Public | Reset a password using its token |
| `GET` | `/me` | Protected | Get the authenticated user's profile |
| `PATCH` | `/profile` | Protected | Update first and last name |
| `POST` | `/change-password` | Protected | Change a local account password |
| `POST` | `/logout` | Protected | Revoke the user's stored refresh token |

Registration requires email verification before password login. Passwords must
be at least eight characters. Email verification tokens expire after 24 hours;
password reset tokens expire after 30 minutes. Google OAuth uses Spring
Security's `/oauth2/authorization/google` start route and redirects back through
the frontend proxy.

### Transactions — `/api/v1/transactions`

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/` | List the authenticated user's transactions |
| `GET` | `/{id}` | Get one of the user's transactions |
| `POST` | `/` | Create a transaction |
| `PUT` | `/{id}` | Update a transaction |
| `DELETE` | `/{id}` | Delete a transaction (`204 No Content`) |

Transaction amounts must be positive and have at most two decimal places.
Categories must belong to the user and match the transaction type (`INCOME` or
`EXPENSE`). The backend assigns the current date when creating a transaction.
Type, category, and date filters in the current UI are applied client-side;
the list endpoint does not accept filter query parameters.

### Categories — `/api/v1/categories`

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/` | List the user's categories |
| `GET` | `/{id}` | Get a category |
| `POST` | `/` | Create a category |
| `PUT` | `/{id}` | Update a category |
| `DELETE` | `/{id}` | Delete a category if no transaction or budget uses it |

Category type is `INCOME` or `EXPENSE`. Names are trimmed and unique per user
and type.

### Budgets — `/api/v1/budgets`

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/` | List the user's budgets |
| `GET` | `/{id}` | Get a budget |
| `POST` | `/` | Create a budget |
| `PUT` | `/{id}` | Update a budget |
| `DELETE` | `/{id}` | Delete a budget (`204 No Content`) |

Budgets require a positive amount, a month, and an expense category. The backend
normalizes the month to its first day and permits one budget per user, category,
and month.

### Statistics — `/api/v1/statistics`

`GET /api/v1/statistics?year=2026&month=12` returns a monthly summary, expense
totals by category, a six-month income/expense trend, and top spending
categories. `year` and `month` are optional; omitted values use the current
month.

### Errors

API errors use a JSON object with `status`, `message`, `errors`, and `timestamp`.
Validation failures include field-level messages. Common status codes include
`400` for invalid input or tokens, `401` for missing/invalid authentication,
`403` for unverified accounts, `404` for missing resources, and `409` for
duplicate or in-use resources.

## Design and client behavior

- Warm-paper and deep-teal palette with light/dark CSS variables.
- Fraunces headings and Plus Jakarta Sans UI text; fonts load from Google Fonts.
- MAD currency formatting with tabular numerals.
- Responsive sidebar and mobile bottom navigation.
- Shared navigation, cards, buttons, inputs, and theme toggle.
- Dashboard charts use Recharts; the selected theme is saved as
  `finance-theme` in local storage.
- Authentication state is persisted in browser local storage by Zustand.

## Tests and checks

Run backend tests from the repository root:

```powershell
.\backend\mvnw.cmd -f .\backend\pom.xml test
```

The Spring context test uses in-memory H2, so the test suite does not require a
local PostgreSQL instance. Unit tests cover authentication, JWT/security,
OAuth2, email behavior, transactions, budgets, and categories.

Run frontend checks:

```powershell
Set-Location .\frontend
npm ci
npm run build
npm run lint
```

`npm run build` runs the TypeScript project build before producing Vite assets.

## Current implementation notes

- The backend exposes forgot-password and reset-password APIs and email
  templates, but the frontend router does not currently include password-reset
  or forgot-password pages.
- The backend exposes a resend-verification API; the frontend does not currently
  include a resend-verification screen.
- Hibernate is configured with `ddl-auto: update` for the PostgreSQL schema.
  No database migration tool is configured.
- The Google login code store is in memory, expires after 60 seconds, and is
  single-use. The current OAuth code exchange flow therefore assumes one backend
  instance.
- Google OAuth requires valid client credentials to sign in, and email features
  require valid SMTP credentials and provider configuration.
