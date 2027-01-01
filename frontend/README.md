# Frontend (React + TypeScript)

React 19, TypeScript, Tailwind CSS, React Router and Recharts, built with Vite.

## Run

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173
```

In development, Vite forwards every `/api/...` request to the backend at `http://localhost:8080`
(see `vite.config.ts`), so start the backend first.

## Build

```bash
npm run build      # type-checks with TypeScript, then builds into dist/
```

For production, set `VITE_API_BASE_URL` to the backend's URL (see `.env.example` and
[docs/06-deployment.md](../docs/06-deployment.md)).

## Layout

| Folder | What's in it |
|---|---|
| `src/api/` | `client.ts`: the only place that makes HTTP requests (adds the token, handles errors). `endpoints.ts`: one typed function per API endpoint |
| `src/auth/` | Who is logged in (`AuthContext`) and route guards by role (`RequireAuth`) |
| `src/components/` | Reusable pieces: buttons, cards, badges, form fields, ticket table, charts, page layout |
| `src/pages/` | One file per screen |
| `src/lib/` | Labels and date formatting, and the `useAsync` data-loading hook |
| `src/types/` | TypeScript types matching the backend's JSON |

Pages: Login · Register · Report an issue · My tickets · Agent queue · Ticket details · Admin
dashboard · Reports · Users · Categories.

Which buttons appear on a ticket comes from the server (`allowedTransitions`, `permissions`),
so the UI never shows an action the backend would refuse.
