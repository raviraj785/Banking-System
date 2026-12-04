# Alder Banking Simulator

Educational banking simulator. No real bank affiliation or real-money transactions.

Alder is a React, TypeScript, and Vite frontend plus a Spring Boot REST API with Spring Security, JPA, and PostgreSQL. Flyway manages the schema and Hibernate validates it. H2 provides a disposable local database.

Customers can register, view balances and transactions in INR, make internal transfers, manage beneficiaries and simulated cards, pay fictional bills, download PDF and CSV statements, view notifications, and change passwords. Staff can review fictional KYC applications. Administrators can view system totals and audit logs.

New accounts start at zero with pending KYC. All funds and payment activity are fictional. The simulator supports only internal transfers and has no connection to banking or identity-verification networks.

## Screenshots

[Desktop dashboard](docs/screenshots/alder-dashboard.png) and [mobile dashboard](docs/screenshots/alder-dashboard-mobile.png) with a newly registered fictional account.

## Local setup on Windows 11

Extract the ZIP to a short path such as `C:\dev`, then open the `Alder-Banking-Simulator` folder in VS Code. In IntelliJ IDEA, open the same folder and import `backend/pom.xml` as a Maven project. Select JDK 21 for the Maven project. For host development, install JDK 21, Maven 3.9+, and Node.js 24. For the container routes, install Docker Desktop with Linux containers.

### Option A — Run frontend, backend, and PostgreSQL in Docker Compose

1. Open PowerShell in the project root. Create the local `.env` file once. This generates a database password and JWT key without printing them.

   ```powershell
   if (Test-Path .env) { throw '.env already exists. Keep it if you already started the database.' }
   $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
   $bytes = New-Object byte[] 48
   try {
       $rng.GetBytes($bytes)
       $databasePassword = [Convert]::ToBase64String($bytes)
       $rng.GetBytes($bytes)
       $signingKey = [Convert]::ToBase64String($bytes)
       @("POSTGRES_PASSWORD=$databasePassword", "JWT_SECRET=$signingKey") |
           Set-Content -LiteralPath .env -Encoding ASCII
   } finally {
       $rng.Dispose()
   }
   ```

2. Validate the Compose configuration and start the stack.

   ```powershell
   docker compose config --quiet
   docker compose up -d --build
   docker compose ps
   ```

3. Wait for the API to return `UP`, then open <http://localhost:5173>. Register a fictional customer account. The frontend proxies API requests to Spring Boot. Flyway creates the schema automatically.

   ```powershell
   Invoke-RestMethod http://localhost:8080/api/actuator/health
   ```

   If startup fails, inspect `docker compose logs backend db`. Use `docker compose down` to stop the stack and retain the database volume. Keep the original database password for that volume. Changing the value in `.env` alone leaves the existing PostgreSQL password in place.

### Option B — Run Java and Vite on Windows with PostgreSQL

1. To run only PostgreSQL in Docker, generate the root `.env` as shown above, then run `docker compose up -d db` from the project root. Port 5432 is exposed on loopback. If you already have native PostgreSQL installed, use a fresh local database instead. As a PostgreSQL administrator connected to the `postgres` database in `psql`, run the following commands. The password prompt accepts a new local credential of your choice.

   ```sql
   CREATE ROLE alder LOGIN;
   \password alder
   CREATE DATABASE alder OWNER alder;
   ```

2. In a PowerShell terminal opened at the project root, start the Spring Boot API. The prompt takes the database password from the root `.env` for the Docker database, or the password you assigned to the native PostgreSQL role. Spring Boot loads its settings from the process environment.

   ```powershell
   $env:SPRING_PROFILES_ACTIVE = 'postgres'
   $env:DB_JDBC_URL = 'jdbc:postgresql://127.0.0.1:5432/alder'
   $env:DB_USERNAME = 'alder'
   $credential = Get-Credential -UserName alder -Message 'Enter the local PostgreSQL password'
   $env:DB_PASSWORD = $credential.GetNetworkCredential().Password
   $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
   $bytes = New-Object byte[] 48
   try {
       $rng.GetBytes($bytes)
       $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
   } finally {
       $rng.Dispose()
   }
   mvn.cmd -f backend/pom.xml spring-boot:run
   ```

3. In a second PowerShell terminal opened at the root, start the frontend.

   ```powershell
   Set-Location frontend
   npm.cmd ci
   npm.cmd run dev
   ```

4. Open <http://localhost:5173> and check the API at <http://localhost:8080/api/actuator/health>. Stop each development process with Ctrl+C. If you started a Docker database, stop it from the root with `docker compose stop db`. Keep the host development processes and Compose application containers on separate runs because both use ports 5173 and 8080.

For a disposable H2 run, generate `JWT_SECRET` as above and start the API without the `postgres` profile. Its in-memory data disappears when the process stops.

### Optional fictional demo data

Use a separate database for seeded demo data. Set `SPRING_PROFILES_ACTIVE` to `postgres,demo`, and provide distinct strong values for `DEMO_CUSTOMER_PASSWORD`, `DEMO_EMPLOYEE_PASSWORD`, and `DEMO_ADMIN_PASSWORD`. The customer logins are `alder-demo-sender` and `alder-demo-receiver`, with accounts `90000000001` and `90000000002`. The staff logins are `alder-demo-employee` and `alder-demo-admin`.

## Configuration and deployment

| Setting | Value |
|---|---|
| `JWT_SECRET` | Required base64-encoded key with at least 32 random bytes |
| `SPRING_PROFILES_ACTIVE` | `postgres` for deployment |
| `DB_JDBC_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection settings |
| `POSTGRES_PASSWORD` | Password for the local Compose database |
| `BANKING_ALLOWED_ORIGINS` | Comma-separated exact frontend origins |
| `PORT` | Backend listening port, defaults to 8080 |
| `VITE_API_BASE_URL` | HTTPS API base URL ending in `/api` for separate frontend hosting |

Use the root `.env.example` for Compose. Additional service settings are documented in `backend/.env.example` and `frontend/.env.example`. Keep local `.env` files outside source control. Enable database TLS for hosted connections according to the provider's instructions.

1. Publish the reviewed release branch to GitHub and run the CI checks in `.github/workflows/ci.yml`.
2. In Render, deploy the backend using the root `render.yaml`. Configure the PostgreSQL connection, a newly generated signing key, and the exact Vercel origin. Confirm `/api/actuator/health` returns `UP`.
3. In Vercel, use the `frontend` root directory and Vite framework preset. Set `VITE_API_BASE_URL` to the deployed backend HTTPS URL plus `/api`. The SPA rewrites are in `frontend/vercel.json`.
4. Complete the [release and rollback checklist](RELEASE.md) before publishing a release tag.

## Security and API

The client keeps session credentials in memory and sends an Authorization bearer header. Reloading requires signing in again. JWT validation checks signature, expiry, issuer, token type, and persisted session state. Refresh rotates the token. Replay, logout, and password changes revoke server sessions. The login limiter is per backend process. Deploy behind HTTPS and configure ingress rate limiting if scaling to multiple instances.

Transfers apply the daily limit per source account on UTC calendar days. Financial mutation routes require an `Idempotency-Key` header. Use the same key to retry the same request and a fresh key for a new operation.

| Path under `/api` | Behavior |
|---|---|
| `POST /auth/register`, `/auth/login`, `/auth/refresh`, `/auth/logout` | Manage a session |
| `GET /auth/me`, `POST /auth/change-password` | Profile and password |
| `GET /accounts/my-accounts`, `/accounts/summary` | Account list and aggregate balances |
| `POST /transactions/transfer`, `GET /transactions/account/{id}` | Internal transfer and ledger |
| `/beneficiaries`, `/bills`, `/cards`, `/notifications` | Customer tools |
| `POST /statements/download/pdf`, `/statements/download/csv` | Downloads |
| `GET /employees/kyc/pending`, `POST /employees/kyc/{id}/verify` | KYC review |
| `GET /admin/stats`, `/admin/audit-logs` | Administration |
| `GET /actuator/health` | Health probe |

## Verification

- Run `mvn -f backend/pom.xml verify`. Supply `POSTGRES_TEST_JDBC_URL`, `POSTGRES_TEST_USERNAME`, and `POSTGRES_TEST_PASSWORD` to also run PostgreSQL tests.
- In `frontend`, run `npm ci`, `npm run lint`, `npm test`, `npm run build`, and `npm audit --audit-level=high`.
- With the backend running, run `npx playwright install chromium` and `npx playwright test` in `frontend`. Use `FRONTEND_URL` to run Playwright against a hosted frontend.
- Follow the [release checklist](RELEASE.md) before publishing.

## Current release status and limitations

- Deployment is paused. The Vercel project was created, and public deployment and end-to-end hosted verification are pending. GitHub publication and Render setup remain for the owner.
- The existing application passed 14 local integration tests across H2 and PostgreSQL, and 4 local Playwright desktop and mobile smoke tests. Docker was unavailable in the packaging environment. The Compose configuration was checked statically, and the container build and runtime still need a Docker-enabled check.
- The demo supports internal simulated transfers, bills, cards, and KYC. It has no real settlement, identity verification, or external banking integrations.
- Refreshing the page clears the browser token state and requires a new sign-in. Rate limiting is per backend process.
