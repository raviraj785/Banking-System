# Release checklist

Import the repository into the authorized Render workspace using the Docker Blueprint. Set `JWT_SECRET`, `DB_JDBC_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `BANKING_ALLOWED_ORIGINS`. Render uses the `postgres` profile and checks `/api/actuator/health`. Use a separate service and database for pre-funded demo accounts.

Connect the Git repository to Vercel and set its root directory to `frontend`. Set `VITE_API_BASE_URL` to the Render HTTPS backend URL plus `/api`. Allow the exact Vercel origin on Render. The SPA rewrites live in `frontend/vercel.json`.

Render Free spins down after 15 minutes idle. Its free PostgreSQL databases expire after 30 days and have no backups. A persistent release needs a managed database with suitable retention and backups. [Render free-tier limits](https://render.com/docs/free) [Vercel Hobby plan](https://vercel.com/docs/plans/hobby)

- [ ] Verify build, lint, JUnit, PostgreSQL tests, Docker, dependency checks, and desktop and mobile Playwright.
- [ ] Confirm the hosted API reports healthy and production logs contain no credentials or tokens.
- [ ] Verify hosted SPA deep links, account registration, zero balance, pending KYC, sign-in, and logout.
- [ ] In a separate demo environment, verify a transfer preserves balance, retries debit once, and bills, cards, KYC, statements, and admin audits work.
- [ ] Record verified URLs and screenshots from fictional accounts.
- [ ] Confirm a rollback target and database recovery point.
- [ ] Merge once the gates pass. Tag `v1.0.0` following live verification.

## Rollback

Re-deploy the last verified frontend and backend revisions. Check the current schema is compatible with the prior backend image before switching traffic. Take a database snapshot before applying a migration. If needed, restore a verified snapshot to a separate database and validate it before changing the connection. Rotate the JWT key after restoring an older database snapshot.
