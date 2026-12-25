# Working on Fireland

Fireland is a Paper plugin for a survival server. The version of Paper is in
[gradle/libs.versions.toml](gradle/libs.versions.toml), and the one of Java in
[buildSrc](buildSrc/src/main/kotlin/fireland.java-conventions.gradle.kts). The code is split into Gradle modules. Only the shops and the workshop are still old code, in `src`. Read [README.md](README.md), [docs/README.md](docs/README.md) and [docs/architecture.md](docs/architecture.md) first,
then the README, RFCs and ADRs of the module you touch.

## Workflow

- Branch from the development branch with `feat/<topic>` or `bugfix/<topic>`, and open one pull request per step into it.
  Ask the maintainer which branch it is. Never stack a pull request on a branch that is not merged.
- A new module or a large change starts with an RFC in its own pull request. Code comes after it is merged.
- Write the failing test first, then the code. What only a running server can show is checked on the Docker test server,
  see [docker/README.md](docker/README.md), or by the bots of [server-tests](server-tests/README.md).
- Ask the maintainer for every product decision instead of choosing. Write the decision in the RFC or an ADR.
- Every manual step on the server (permissions, files of other plugins, settings) goes in [docs/upgrade.md](docs/upgrade.md).
- Never run `./gradlew deploy`: it uploads to the production server.
- Commit messages start with `Feat:`, `Fix:`, `Refactor:`, `Docs:`, `Build:` or `Chore:`, in English. Never force push.

## Code

- English only: code, Javadoc, docs, commit messages. The game texts are in `messages_fr.yml` and `messages_en.yml`.
- No inline comments. Public types and methods have Javadoc with every tag, and so does any other method that has a Javadoc.
- Fields start with `m_`, parameters with `_`. Braces go on a new line. Checkstyle fails the build, see [config](config).
- Keep it simple: no interface, layer or option without a present need. Prefer immutable records.
- A rule of the game never depends on Bukkit when it can be avoided, so it can be tested without a server.
- Publish a custom event when other modules may react to a fact. Call a service directly when the caller needs the answer.
- Never swallow an error: log its cause, and show the player a clear message instead of a wrong value.

## Modules

The arrows of [docs/architecture.md](docs/architecture.md) are the only dependencies allowed.

| Module | Role |
|---|---|
| `core` | Database, migrations, messages, commands, permissions, events, sessions. No game rule |
| `common` | Small game helpers that two modules need, such as a player argument |
| `items` | Every item by its identifier: create, recognize, give |
| `analytics`, `economy`, ... | One area of the game each |
| `server-tests` | Bots that play on a real server. Never in `Fireland.jar` |
| `src` | The plugin: it only starts, links and stops the modules. Never a rule. The shops and the workshop wait there for `trade` |

- SQL goes through `core.persistence.Sql`. Dates are stored in UTC. A new table is a numbered script in
  `src/main/resources/db/<module>/`, never an edited one.
- Items are created and recognized with `ItemCatalog`, never by their displayed name or with a command.
- Each module has `README.md`, `docs/architecture.md` (C4 in a Mermaid `flowchart`), `docs/rfc/` and `docs/adr/`. Start from
  [docs/templates](docs/templates).

## Saving

What a player owns is saved in one tick with the world: inventory, money, bank, thirst, experience, quests, crafts, factions
and bunkers. It happens on the save of the main world, when any player leaves and when the server stops, always for everybody:
a save of one player alone would copy or lose what they exchanged with the others. Paper's own player save is off
(`player-auto-save.rate: 0`). `HeldItems` adds the items on the cursor and in a crafting grid, which Paper never saves. A spend
is saved at the same moment as what it buys. Only tokens spent on something that is not an item (skin, pet, booster), and tokens
received from the shop, a vote or the staff, are written at once.

## Commands

```sh
./gradlew build
./gradlew :economy:test
docker compose up --build server
```

The tests of `core` and of the repositories use a real MariaDB through Testcontainers, so Docker must run. The build fails when
a test is skipped, because MockBukkit skips what it cannot run.
