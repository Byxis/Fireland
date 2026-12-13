# ADR 0006: tests on a real MariaDB

- Status: accepted
- Date: 2026-12-13

## Context

The first tests used H2, a database in memory that imitates MariaDB. It refuses the real scripts of the plugin, so the tests
had to create a different table and proved less.

## Decision

Start a real MariaDB in Docker with Testcontainers. `TestDatabase` gives each test its own empty database. It is in the test
fixtures of `core`, so other modules can use it too.

## Other options

- **H2:** faster to start, but it does not test what runs on the server.
- **The database of the test server:** the tests would depend on its content and could damage it.

## Consequences

- The tests run the same scripts and queries as the server.
- Docker is needed to run the tests, but not to build the jar.
- The first test waits a few seconds for the database.
