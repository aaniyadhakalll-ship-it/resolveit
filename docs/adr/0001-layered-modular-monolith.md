# ADR 0001: Modular monolith with layered architecture

**Status:** Accepted · **Stage:** 1

## Context
ResolveIT needs user management, incidents, classification, auditing and reporting. These could be one application or several separate services.

## Options considered
1. **Microservices.** A separate deployable service per area (users, incidents, reporting).
2. **Modular monolith.** One application, split internally into feature packages, each layered (controller → service → repository).

## Decision
Option 2: a **modular monolith**.

## Why
- Microservices solve problems of large organisations (many teams deploying independently, very different scaling needs). We have one developer and modest load.
- Microservices add real costs: network calls between services, distributed transactions, multiple deployments and harder debugging.
- Creating a ticket must save the incident **and** its audit entry together. In one application that's a single database transaction. Across services it's a hard problem.
- Clean feature packages keep the option open. If one module ever needed to become its own service, its boundaries already exist.

## Consequences
- One deployable JAR and one database. Simple to run and deploy.
- We must keep discipline: packages should talk to each other through services, not reach into each other's repositories.
