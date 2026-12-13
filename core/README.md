# core

The tools that every module uses: database, messages, commands and known players. This module has no game rule and does not
know any other module.

- [Architecture](docs/architecture.md)
- Design:
  - [RFC 0001, the core module](docs/rfc/0001-core-module.md)
  - [RFC 0002, sessions, menus, permissions and events](docs/rfc/0002-sessions-menus-permissions-events.md), a draft
- Decisions:
  - [ADR 0001, MariaDB only](docs/adr/0001-mariadb-only.md)
  - [ADR 0002, our own migration runner](docs/adr/0002-own-migration-runner.md)
  - [ADR 0003, MiniMessage texts in one file per language](docs/adr/0003-minimessage-texts.md)
  - [ADR 0004, Brigadier commands](docs/adr/0004-brigadier-commands.md)
  - [ADR 0005, known players in memory](docs/adr/0005-known-players-in-memory.md)
  - [ADR 0006, tests on a real MariaDB](docs/adr/0006-tests-on-a-real-mariadb.md)
  - [ADR 0007, events between modules](docs/adr/0007-events-between-modules.md), proposed

## How to

### Add a text

1. Add the text to `messages_fr.yml` and `messages_en.yml`.
2. Add its key to the enum of the module that implements `MessageKey`.
3. Send it: `messages.success(player, EconomyMessage.TOKENS_RECEIVED, Placeholder.unparsed("amount", "50"))`.

### Change the tables

1. Add a numbered script in `src/main/resources/db/<module>/`, for example `002_add_language.sql`.
2. Add its name at the end of the list of the module, like `CoreSchema` does.

Never edit a script that was already released: servers that applied it will not run it again.

### Add a command

Write a class that implements `CommandProvider`, then pass it to `CommandRegistrar.register` while the plugin starts.

### Find a player

`PlayerDirectory.findByName` and `find` work for any player who joined once, connected or not, and never block.

## Tests

```sh
./gradlew :core:test
```

Docker must be running, because the tests use a real MariaDB. The coverage report is written to
`core/build/reports/jacoco/test/html/index.html`.

Other modules can use `TestDatabase` in their own tests:

```kotlin
testImplementation(testFixtures(project(":core")))
```
