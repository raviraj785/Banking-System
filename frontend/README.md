# Alder Banking frontend

React, TypeScript, and Vite frontend for the fictional Alder Banking Simulator. See the [project README](../README.md) for Windows setup, PostgreSQL, Docker Compose, deployment, and known limitations.

From this directory, run `npm ci`, then `npm run dev`. Start the Spring Boot API on port 8080. Vite forwards requests to `/api` to the local backend. Run `npm test`, `npm run lint`, and `npm run build` to check the frontend. With the API running, run `npx playwright install chromium` and `npx playwright test` for browser smoke tests.

The Docker image serves the production build and forwards `/api/` to the Compose backend service. On Vercel, set `VITE_API_BASE_URL` to the HTTPS backend origin followed by `/api`.
