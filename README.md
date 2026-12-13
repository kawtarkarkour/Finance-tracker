# Finance Tracker

## Run with Docker Compose

Requirements: Docker Desktop (or Docker Engine) with the Compose plugin.

1. Copy `.env.example` to `.env`.
2. Set `POSTGRES_PASSWORD` to a local database password.
3. Generate a Base64-encoded random 32-byte JWT key and set `JWT_SECRET_KEY`.
   In PowerShell:

   ```powershell
   $bytes = New-Object byte[] 32
   [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
   [Convert]::ToBase64String($bytes)
   ```

4. Start the application from the repository root:

   ```powershell
   docker compose up --build
   ```

5. Open <http://localhost:5173>.

The frontend's Nginx server forwards API and OAuth requests to the backend.
PostgreSQL data is stored in the `postgres_data` Docker volume and survives
container restarts. To stop the application, run `docker compose down`.

Google sign-in requires real `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`
values in `.env`; without them, the stack starts with local placeholder values
and Google sign-in will not work. Set the Google OAuth authorized redirect URI to
`http://localhost:5173/login/oauth2/code/google`. Email delivery requires the
SMTP settings in `.env`.

For a non-local deployment, set a unique strong `POSTGRES_PASSWORD` and
`JWT_SECRET_KEY`, configure `FRONTEND_URL` to the public frontend origin, and
set the OAuth redirect URI to the matching public callback URL. Do not use
development credentials in production.
