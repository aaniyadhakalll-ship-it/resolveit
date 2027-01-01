# ResolveIT: Deployment

Three pieces go online separately:

| Piece | Recommended host | Why |
|---|---|---|
| **Database** (PostgreSQL) | **Neon** or **Render PostgreSQL** | Managed Postgres: backups and updates are handled for you |
| **Backend** (Spring Boot) | **Render** (Docker web service) | Builds straight from `backend/Dockerfile` on every push |
| **Frontend** (React) | **Vercel** or **Netlify** | Made for static React sites; free HTTPS and a global CDN |

Alternatives that work the same way: Railway or Fly.io for the backend, Supabase for the database.
Free tiers and their limits change often, so check each provider's current pricing page.
Free backends usually "sleep" when idle, and the first request after a while can take
30–60 seconds. Mention that when you share the demo link.

## 1. Database

1. Create a PostgreSQL database (version 16 or newer).
2. Copy the connection details. You need three values for the backend:
   - `DB_URL` in JDBC form: `jdbc:postgresql://HOST:5432/DBNAME?sslmode=require`
     (providers often show `postgresql://user:pass@host/db`; rewrite it into this form and
     move the user and password into the two variables below)
   - `DB_USERNAME`
   - `DB_PASSWORD`

You don't create any tables yourself: Flyway creates them on the backend's first start.

## 2. Backend on Render

1. Push the repo to GitHub.
2. Render → **New → Web Service** → connect the repo.
3. Settings:
   - **Root directory:** `backend`
   - **Runtime:** Docker (Render finds `backend/Dockerfile`)
   - **Health check path:** `/actuator/health`
4. **Environment variables** (Render → Environment):

   | Variable | Value |
   |---|---|
   | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | From step 1 |
   | `JWT_SECRET` | Output of `openssl rand -base64 48`. **Use a new one, not your local one.** |
   | `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Your first admin account (password ≥ 12 characters) |
   | `CORS_ALLOWED_ORIGINS` | Your frontend URL, e.g. `https://resolveit.vercel.app` (set after step 3) |
   | `DEMO_DATA_ENABLED` | `true` for a portfolio demo, `false` for real use |
   | `DEMO_PASSWORD` | A demo password you're happy to share with recruiters (only if demo data is on) |

   Render sets `PORT` itself, and the app reads it.
5. Deploy. Check `https://YOUR-BACKEND.onrender.com/actuator/health` returns `{"status":"UP"}`
   and `/swagger-ui.html` loads.

## 3. Frontend on Vercel

1. Vercel → **Add New Project** → import the repo.
2. Settings:
   - **Root directory:** `frontend`
   - **Framework preset:** Vite (build command `npm run build`, output `dist`)
3. **Environment variable:** `VITE_API_BASE_URL` = `https://YOUR-BACKEND.onrender.com`
4. Deploy, then copy the Vercel URL into the backend's `CORS_ALLOWED_ORIGINS` and redeploy the backend.

`frontend/vercel.json` makes every URL serve `index.html`, so refreshing on a page like
`/tickets/12` works. (`frontend/public/_redirects` does the same on Netlify.)

## 4. After deploying

- Log in with the admin account. If demo data is on, try the demo accounts too.
- Put the live URL in the README (the "Live demo" line) and in your resume.
- Keep `JWT_SECRET`, database passwords and `ADMIN_PASSWORD` only in the hosting dashboards,
  never in the repo.

## Production checklist

- [ ] New `JWT_SECRET` generated just for production
- [ ] `CORS_ALLOWED_ORIGINS` lists only your frontend URL
- [ ] Database URL uses `sslmode=require`
- [ ] CI is green on `main` before deploying
- [ ] `DEMO_DATA_ENABLED=false` for anything other than a demo
