# ADR 0002: Stateless JWT authentication

**Status:** Accepted (details finalised in Stage 5) · **Stage:** 1

## Context
The React frontend and Spring Boot backend are separate applications. The backend must know who sent each request and what role they have.

## Options considered
1. **Server sessions + cookie.** The server stores "session 123 = Priya" in memory or a database, and the browser sends a cookie.
2. **JWT (JSON Web Token).** At login the server gives the browser a signed token containing the user's ID and role. The browser sends it in the `Authorization` header and the server verifies the signature.

## Decision
Option 2: **short-lived JWT access tokens** (about 60 minutes), signed with a secret from an environment variable, sent as `Authorization: Bearer <token>`.

## Why
- **Stateless:** the server doesn't store sessions, so it's easy to run more than one copy of the backend.
- It's the common pattern for a single-page app talking to a REST API, so it's widely recognised by employers.
- Spring Security has built-in support for validating JWTs.

## Trade-offs we accept
- A JWT can't easily be "cancelled" before it expires. **Mitigation:** short expiry, and the server re-checks that the user is still active and still has that role on sensitive actions.
- Where the browser keeps the token matters for security. We keep it in memory (and optionally sessionStorage) rather than localStorage, and will document this choice in Stage 5.
- Refresh tokens are a possible later improvement, out of scope for version 1.
