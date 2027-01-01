# ADR 0003: Flyway for database migrations

**Status:** Accepted · **Stage:** 1 (updated Stage 4)

## Context
The database structure will change many times while building. Every copy of the database (your laptop, test runs, production) must end up identical.

## Options considered
1. **Hibernate auto-DDL** (`ddl-auto=update`). Hibernate guesses table changes from the Java entities at startup.
2. **Flyway migrations.** We write numbered SQL files (`V1__init_schema.sql`, `V2__...`) and Flyway applies any that haven't run yet.

## Decision
Option 2: **Flyway**, with Hibernate set to `ddl-auto: none`, so Hibernate never touches the schema.

## Why
- Auto-DDL can't rename or drop columns safely and can silently do the wrong thing. It's not used in production at real companies.
- Migration files are code: reviewed, version-controlled, and replayable from an empty database.
- Writing the SQL ourselves means we control constraints and indexes exactly (see [03-database.md](../03-database.md)).

## How we catch mismatches between entities and tables
Hibernate's `validate` mode compares entities to tables at startup, but its type comparison is
strict about PostgreSQL-specific types (e.g. `timestamptz` vs Java `Instant`) and can
refuse to start over harmless differences. Instead, the **integration tests run every query
against a real PostgreSQL** (Testcontainers) with the real migrations applied. A wrong column
name or type fails a test in CI, before anything is deployed.

## Consequences
- Never edit a migration that has already run. To change something, add a new one.
- Demo data is not a migration; it's seeded by `DemoDataSeeder` only when explicitly enabled.
