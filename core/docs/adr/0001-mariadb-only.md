# ADR 0001: MariaDB only

- Status: accepted
- Date: 2026-12-13

## Context

The plugin could use MySQL or PostgreSQL. The tables of the players only work on MariaDB, and nobody uses PostgreSQL.

## Decision

Support MariaDB only, with its own driver, `mariadb-java-client`.

## Other options

- **Keep both:** every query would have to work and be tested on two databases.
- **Keep the MySQL driver:** it works with MariaDB but is made for another database, and it adds protobuf to the jar.

## Consequences

- Queries can use the syntax of MariaDB.
- The `type` setting in `config.yml` no longer does anything and can be removed.
