# ADR 0002: our own migration runner

- Status: accepted
- Date: 2026-12-13

## Context

Tables were created by `CREATE TABLE` statements spread over the code, with no trace of what a server had already applied.

## Decision

Run numbered SQL scripts from one small class, `MigrationRunner`. Each module lists its scripts, and the `schema_migrations`
table remembers the ones that ran.

## Other options

- **Flyway or Liquibase:** complete, but they add a large library to the jar for a need of about a hundred lines.

## Consequences

- There is no way back: to undo a script, write a new one.
- The runner does not notice that an old script was edited.
- MariaDB cannot undo a table change, so each script must be safe to run twice.
