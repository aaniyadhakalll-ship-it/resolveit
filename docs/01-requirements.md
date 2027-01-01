# ResolveIT: Requirements

This document says **what** ResolveIT must do and **for whom**. It does not say how the system will be built; that's [02-architecture.md](02-architecture.md).

> **Why write requirements first?** Code is expensive to change and words are cheap. If we find out in Stage 9 that employees should never see internal notes, we might have to rewrite the database, the API and the UI. Deciding it now costs one sentence. Every rule here gets an ID (like `FR-12`) so tests and code comments can point back to it.

---

## 1. Users and roles

ResolveIT has three **roles**. A role is a label on a user account that decides what that user is allowed to do.

| Role | Who they are in real life | Main goal |
|---|---|---|
| `EMPLOYEE` | Anyone at the company: an accountant, a designer, an intern | "Get my problem fixed and know what's happening" |
| `AGENT` | A member of the IT support team | "Work through my tickets fast, most urgent first" |
| `ADMIN` | IT manager or team lead | "See how the IT team is doing, and manage who has access" |

**Important rule (FR-3):** Anyone who signs up on their own becomes an `EMPLOYEE`. Only an admin can make someone an agent or an admin. Otherwise anyone could register as an admin and read everything. The very first admin account is created from environment settings when the app first starts.

---

## 2. Functional requirements

*Functional* means "things the system does".

### 2.1 Accounts and access

| ID | Requirement |
|---|---|
| FR-1 | A person can register with full name, work email and password. Email must be unique. |
| FR-2 | A registered user can log in with email and password and receives a login token. |
| FR-3 | Self-registered users always get the `EMPLOYEE` role. |
| FR-4 | An admin can change a user's role and deactivate a user. Deactivated users cannot log in. |
| FR-5 | Every API request except register and login requires a valid token. |
| FR-6 | Permissions (section 3) are checked **on the server** for every request, not only hidden in the UI. |

### 2.2 Submitting tickets (employees)

| ID | Requirement |
|---|---|
| FR-10 | An employee can submit a ticket with: **title** (5–120 chars), **description** (10–5000 chars), **category**, **severity** and **impact scope**. |
| FR-11 | Categories: Hardware, Software, Network, Account Access, Security, System Outage. Admins can add more later. |
| FR-12 | **Severity** is how badly the problem blocks the person reporting it: `MINOR` (annoying, I can still work), `MAJOR` (I can only do part of my work) or `BLOCKING` (I can't work at all). |
| FR-13 | **Impact scope** is how many people are affected: `JUST_ME`, `MY_TEAM`, `MULTIPLE_TEAMS` or `WHOLE_COMPANY`. |
| FR-14 | On submission, the system sets an initial **priority** using the classification engine (section 5) and the status `OPEN`. |
| FR-15 | An employee sees a list of their own tickets with status, priority and last-updated time, and can open any of them. |
| FR-16 | An employee **never** sees other employees' tickets. Asking for one returns "not found", so the response doesn't even reveal that it exists. |

> **Design note: severity vs. priority.** These sound similar but come from different people. *Severity* is the employee's description of their own situation. *Priority* is the IT team's decision about what to work on first. One person's "BLOCKING" laptop problem may be less urgent than a "MINOR" problem affecting the whole company. Keeping both lets the engine use the employee's input without letting employees set priority directly.

### 2.3 Managing tickets (agents and admins)

| ID | Requirement |
|---|---|
| FR-20 | Agents see a queue of tickets that are assigned to them or unassigned, filterable by status (including "needs work" = open, in progress or pending), priority and category, and sortable by priority or age. They can also search all tickets. |
| FR-21 | An agent can assign a ticket to any active agent, including themselves, or unassign it. |
| FR-22 | An agent can change status, but only along the allowed transitions (section 4). |
| FR-23 | An agent can change priority. A **reason** is required whenever they override the engine's suggestion. |
| FR-24 | An agent can add **public comments** (visible to the employee) and **internal notes** (visible only to agents and admins). |
| FR-25 | Moving a ticket to `RESOLVED` requires a **resolution note** that explains the fix. |
| FR-26 | Anyone allowed to see a ticket can view its activity history. Employees see only public events. |

### 2.4 Employee follow-up

| ID | Requirement |
|---|---|
| FR-30 | An employee can comment on their own ticket, for example to answer a question from the agent. |
| FR-31 | When their ticket is `RESOLVED`, the employee can **confirm** (→ `CLOSED`) or **reopen** (→ `IN_PROGRESS`) with a comment explaining why. |

### 2.5 Audit trail

| ID | Requirement |
|---|---|
| FR-40 | The system records a history entry for: ticket created, status changed, priority changed (including whether it was engine or manual), assignment changed, and resolution note added. |
| FR-41 | Each entry stores **who** did it, **when**, **what changed** (old value → new value) and an optional reason. |
| FR-42 | History entries can never be edited or deleted through the application. There is no update or delete operation for them anywhere in the code. |

### 2.6 Reporting (admins)

| ID | Requirement |
|---|---|
| FR-50 | The admin dashboard shows: total incidents, open incidents, critical incidents, resolved incidents, and average resolution time (from creation to resolution; if a ticket is reopened, its latest resolution counts). |
| FR-51 | Breakdown charts: incidents by priority and by category. |
| FR-52 | Trend chart: incidents created vs. resolved per day or week over a chosen date range. |
| FR-53 | Admins can manage categories: add, rename, deactivate. Categories that are in use are deactivated, never deleted. |

---

## 3. Permission matrix

Enforced in the backend. ✅ = allowed, — = refused with **403 Forbidden** (or **404** where revealing existence would leak information).

| Action | Employee | Agent | Admin |
|---|:---:|:---:|:---:|
| Register / log in | ✅ | ✅ | ✅ |
| Submit a ticket | ✅ | ✅ | ✅ |
| View **own** tickets | ✅ | ✅ | ✅ |
| View **all** tickets | — | ✅ | ✅ |
| Comment on own ticket | ✅ | ✅ | ✅ |
| Comment on any ticket | — | ✅ | ✅ |
| Write / read internal notes | — | ✅ | ✅ |
| Assign tickets | — | ✅ | ✅ |
| Change status (any allowed transition) | — | ✅ | ✅ |
| Confirm or reopen own resolved ticket | ✅ | ✅ | ✅ |
| Change priority | — | ✅ | ✅ |
| View history (public events only) | own tickets | — | — |
| View full history | — | ✅ | ✅ |
| Reporting dashboard | — | — | ✅ |
| Manage users and roles | — | — | ✅ |
| Manage categories | — | — | ✅ |

---

## 4. Ticket lifecycle

A ticket is always in exactly one **status**. Only the arrows below are allowed. Anything else is rejected with **409 Conflict**.

```mermaid
stateDiagram-v2
  [*] --> OPEN: employee submits
  OPEN --> IN_PROGRESS: agent starts work
  IN_PROGRESS --> PENDING: waiting on employee or vendor
  PENDING --> IN_PROGRESS: information received
  IN_PROGRESS --> RESOLVED: agent adds resolution note
  RESOLVED --> CLOSED: employee confirms, or agent/admin closes
  RESOLVED --> IN_PROGRESS: employee reopens
  OPEN --> CLOSED: agent/admin closes as duplicate or invalid (reason required)
  CLOSED --> [*]
```

| From → To | Who | Extra rule |
|---|---|---|
| OPEN → IN_PROGRESS | Agent, Admin | Ticket gets assigned to the actor if unassigned |
| IN_PROGRESS → PENDING | Agent, Admin | Reason required ("waiting for…") |
| PENDING → IN_PROGRESS | Agent, Admin | n/a |
| IN_PROGRESS → RESOLVED | Agent, Admin | Resolution note required (FR-25) |
| RESOLVED → CLOSED | Ticket owner, Agent, Admin | n/a |
| RESOLVED → IN_PROGRESS | Ticket owner, Agent, Admin | Reason required |
| OPEN → CLOSED | Agent, Admin | Reason required (duplicate / invalid) |

`CLOSED` is final. A new problem means a new ticket.

> **Why so strict?** If anything could jump anywhere, reports would lie. A ticket closed without ever being resolved has no resolution time. These rules live in a single class (`StatusTransitionPolicy`), so they can be tested on their own.

---

## 5. Automatic priority classification (first draft)

The engine looks at **category**, **severity**, **impact scope** and keywords in the **title and description**, then suggests a priority. Rules are checked **in order, and the first rule that matches wins**. The rule's ID is saved on the ticket so anyone can see *why* it got that priority.

| Order | Rule ID | If… | Then |
|---|---|---|---|
| 1 | `OUTAGE_WIDE` | Category is System Outage **and** scope is Multiple Teams or Whole Company | **CRITICAL** |
| 2 | `SECURITY_SEVERE` | Category is Security **and** (severity is Blocking **or** scope is wider than Just Me) | **CRITICAL** |
| 3 | `SECURITY_ANY` | Category is Security | **HIGH** |
| 4 | `OUTAGE_LOCAL` | Category is System Outage | **HIGH** |
| 5 | `ACCESS_MULTI` | Category is Account Access **and** scope is wider than Just Me | **HIGH** |
| 6 | `COMPANY_WIDE` | Scope is Whole Company (any category) | **HIGH** |
| 7 | `ROUTINE_REQUEST` | Category is Software, severity is Minor, and the text contains a routine keyword (install, request, licence/license, upgrade) | **LOW** |
| 8 | `ACCESS_SINGLE` | Category is Account Access | **MEDIUM** |
| 9 | `BLOCKING_INDIVIDUAL` | Severity is Blocking | **MEDIUM** |
| — | `DEFAULT` | Nothing above matched | Minor → **LOW**, otherwise **MEDIUM** |

These cover every example in the original brief:

| Brief example | Rule that fires | Result |
|---|---|---|
| Complete system outage | `OUTAGE_WIDE` | Critical ✅ |
| Security incident | `SECURITY_SEVERE` / `SECURITY_ANY` | Critical or High ✅ |
| Multiple employees unable to log in | `ACCESS_MULTI` | High ✅ |
| Individual login issue | `ACCESS_SINGLE` | Medium ✅ |
| Routine software installation | `ROUTINE_REQUEST` | Low ✅ |

Requirements for the engine itself:

| ID | Requirement |
|---|---|
| FR-60 | The engine is a **separate component** from ticket management. The ticket service asks it for a result; it never changes tickets itself. |
| FR-61 | Each rule is its own small class, so adding a rule doesn't mean editing the others. |
| FR-62 | Keyword lists and rule order are set in configuration (`application.yml`), not hard-coded. |
| FR-63 | The engine needs no database or web server, so it can be unit-tested with plain Java objects. |
| FR-64 | The result includes the priority **and** the rule ID that produced it. |

---

## 6. Non-functional requirements

*Non-functional* means "qualities the system must have", as opposed to features.

| ID | Quality | Requirement |
|---|---|---|
| NFR-1 | Security | Passwords are stored only as BCrypt hashes, never as plain text. |
| NFR-2 | Security | Login tokens expire (target: 60 minutes). |
| NFR-3 | Security | No secrets (database passwords, token signing keys) appear in the code or Git history. They come from environment variables. |
| NFR-4 | Security | Internal notes are filtered out on the server before a response is built, not in the UI. |
| NFR-5 | Reliability | Database structure changes only through versioned migration files (Flyway). |
| NFR-6 | Consistency | All errors come back in one JSON format: `{ status, error, message, path, timestamp, fieldErrors? }`. |
| NFR-7 | Correctness | All input is validated on the server, even if the UI also validates it. |
| NFR-8 | Performance | Lists are paginated (default 20 per page) so they stay fast as data grows. |
| NFR-9 | Testability | Business rules (classification, status transitions, permissions) have unit tests. Main API flows have integration tests. |
| NFR-10 | Documentation | Every endpoint appears in Swagger UI. |
| NFR-11 | Accessibility | The UI meets basic WCAG practice: labelled form fields, keyboard navigation, and status shown with text as well as colour. |
| NFR-12 | Time | All timestamps are stored in UTC and shown in the user's local time. |

---

## 7. Out of scope (for now)

Deliberately **not** in version 1, to keep the project finishable. Each would make a good "future improvement" to discuss in interviews:

- Email or Slack notifications
- File attachments on tickets (screenshots)
- SLA timers ("Critical must be answered within 1 hour")
- AI / machine-learning classification
- Single sign-on (company Microsoft/Google login)
- Multiple companies in one installation
