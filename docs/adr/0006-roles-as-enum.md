# ADR 0006: Roles as an enum column, not a table

**Status:** Accepted · **Stage:** 2

## Context
The brief suggests a `Role` entity. We need three roles (Employee, Agent, Admin), each user has
exactly one, and the code behaves differently for each.

## Options considered
1. A `roles` table plus a `user_roles` join table (many-to-many).
2. A `role` text column on `users`, mapped to a Java `enum`, guarded by a `CHECK` constraint.

## Decision
Option 2.

## Why
- One role per user, so a many-to-many table models something that can't happen.
- The roles are fixed in code (`@PreAuthorize("hasRole('ADMIN')")`, `Role.isStaff()`). Adding a
  row to a `roles` table wouldn't give it any permissions anyway, so a code change would still be needed.
- No join on every request, and the enum gives compile-time safety: a typo like
  `Role.ADMNI` doesn't compile.

## When we'd revisit
If admins need to create custom roles with their own permission sets, move to a `roles` +
`permissions` model.
