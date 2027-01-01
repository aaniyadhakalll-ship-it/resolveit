# ResolveIT: API reference

The live, interactive version of this page is **Swagger UI** at
`http://localhost:8080/swagger-ui.html` (generated from the code, so it's always current).
The raw OpenAPI spec is at `/v3/api-docs`.

All endpoints except register/login need the header `Authorization: Bearer <token>`.
All bodies are JSON. All errors use one shape (see the end of this page).

## Authentication

| Method | Path | Who | Body → Response |
|---|---|---|---|
| POST | `/api/auth/register` | Public | `{fullName, email, password}` → **201** `{token, expiresAt, user}` |
| POST | `/api/auth/login` | Public | `{email, password}` → **200** `{token, expiresAt, user}` |
| GET | `/api/users/me` | Logged in | → `UserResponse` |
| GET | `/api/users/assignable` | Agent, Admin | → `[{id, fullName, role}]` |

Self-registration always creates an `EMPLOYEE`. A `role` field in the body is ignored.

## Incidents

| Method | Path | Who | Notes |
|---|---|---|---|
| POST | `/api/incidents` | Logged in | `{title, description, categoryId, severity, impactScope}` → **201** + `Location` header. Priority is set by the engine. |
| GET | `/api/incidents` | Logged in | Paginated search. Employees only ever get their own tickets. |
| GET | `/api/incidents/{id}` | Reporter, Agent, Admin | Includes `allowedTransitions` and `permissions` for the caller |
| PATCH | `/api/incidents/{id}/status` | Depends on transition | `{status, reason?, resolutionNote?}` |
| PATCH | `/api/incidents/{id}/priority` | Agent, Admin | `{priority, reason}` (reason required) |
| PUT | `/api/incidents/{id}/assignee` | Agent, Admin | `{assigneeId}` or `{assigneeId: null}` to unassign |
| GET | `/api/incidents/{id}/history` | Reporter, Agent, Admin | Employees don't get internal events |
| GET | `/api/incidents/{id}/comments` | Reporter, Agent, Admin | Employees don't get internal notes |
| POST | `/api/incidents/{id}/comments` | Reporter, Agent, Admin | `{body, internal}`; `internal: true` is staff only |

**Search parameters** for `GET /api/incidents`:

| Param | Meaning |
|---|---|
| `status` | One status, e.g. `OPEN` |
| `activeOnly=true` | Open, in progress or pending (ignored if `status` is given) |
| `priority`, `categoryId` | Exact match |
| `q` | Text search in title and description |
| `queue=true` | Staff: assigned to me **or** unassigned |
| `assigneeId`, `unassigned=true` | Staff only |
| `reportedByMe=true` | Tickets I reported (always on for employees) |
| `sort` | `newest` (default), `oldest`, `priority`, `updated` |
| `page`, `size` | Zero-based page; size 1–100, default 20 |

### Example: create a ticket

```http
POST /api/incidents
Authorization: Bearer eyJhbGciOi...
Content-Type: application/json

{
  "title": "Team can't log in to the CRM",
  "description": "Everyone in sales sees access denied since this morning.",
  "categoryId": 4,
  "severity": "BLOCKING",
  "impactScope": "MY_TEAM"
}
```

```http
HTTP/1.1 201 Created
Location: /api/incidents/42

{
  "id": 42,
  "status": "OPEN",
  "priority": "HIGH",
  "prioritySource": "ENGINE",
  "allowedTransitions": [],
  "permissions": { "canComment": true, "canAddInternalNote": false, "canChangePriority": false, "canAssign": false },
  ...
}
```

(`classificationRule: "ACCESS_MULTI"` is included only when an agent or admin asks.)

### Example: resolve a ticket

```http
PATCH /api/incidents/42/status
{ "status": "RESOLVED", "resolutionNote": "Restored the Sales-CRM directory group." }
```

Without `resolutionNote`, this returns **400**. `OPEN → RESOLVED` returns **409**, because it isn't an allowed transition.

## Categories

| Method | Path | Who |
|---|---|---|
| GET | `/api/categories` | Logged in (active only) |
| GET | `/api/admin/categories` | Admin (all) |
| POST | `/api/admin/categories` | Admin: `{name, description?, kind}` |
| PATCH | `/api/admin/categories/{id}` | Admin: any of `{name, description, kind, active}` |

## Admin: users

| Method | Path | Notes |
|---|---|---|
| GET | `/api/admin/users?role=&q=&page=&size=` | Paginated |
| PATCH | `/api/admin/users/{id}` | `{role?, active?}`. Admins can't demote or deactivate themselves. |

## Reports (admin)

| Method | Path | Returns |
|---|---|---|
| GET | `/api/reports/summary` | totals, open, critical, resolved, `averageResolutionHours`, overrides |
| GET | `/api/reports/by-priority?openOnly=` | all four priorities with counts (zeros included) |
| GET | `/api/reports/by-category?openOnly=` | every category with counts |
| GET | `/api/reports/trends?from=2027-01-01&to=2027-01-31&interval=day\|week` | created vs resolved per period (max 366 days) |

## Status codes

| Code | When |
|---|---|
| 200 / 201 | Success / created |
| 400 | Validation failed, or a business rule needs more input (e.g. missing reason) |
| 401 | No token, bad token, expired token, or deactivated account |
| 403 | Logged in but not allowed (wrong role, internal note as employee) |
| 404 | Doesn't exist, **or** an employee asking for someone else's ticket |
| 409 | Illegal status transition, duplicate email/category, or a concurrent edit |

## Error format

```json
{
  "timestamp": "2027-01-10T15:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "fieldErrors": [{ "field": "password", "message": "must contain at least one letter and one number" }]
}
```
