# RFC 0001: the core module

- Status: accepted
- Date: 2026-12-13

## Goal

Give every module the same tools, so that a module only contains its own rules. This part covers the database, the messages,
the commands and the known players.

Menus, player sessions and permissions are left out. They have their own [RFC](0002-sessions-menus-permissions-events.md), before their code.

## Design

| Package | Main classes | Role |
|---|---|---|
| `persistence` | `Database`, `MigrationRunner`, `CoreSchema` | One connection pool, and numbered SQL scripts that run once |
| `message` | `Messages`, `Translations`, `MessageKey` | Texts in the language of each reader |
| `command` | `CommandProvider`, `CommandRegistrar` | One class per command |
| `player` | `PlayerDirectory`, `PlayerRepository` | Name to identifier, and back |

The old code in `src` uses the module through two adapters, `DatabaseManager` and `DbConnection`. They disappear with the last
code that needs them. `core` never uses the old code, and the build enforces it.

## Edge cases

| Case | What happens |
|---|---|
| The database cannot be reached when the server starts | The plugin does not start, and the error is logged |
| A setting is missing in `config.yml` | The plugin does not start, and the error names the setting |
| An SQL script fails | The next ones do not run, and it runs again at the next start |
| A server already has the tables | They are kept with their data |
| A text is missing from the file of the server | The text shipped with the plugin is used |
| A text is not translated | The French text is used |
| A message file is not valid YAML | The plugin does not start, and the error names the file |
| A player puts a tag in their own text | It is shown as plain text |
| A player changes name | The old name no longer finds them |
| Two players had the same name one after the other | The name finds the last one seen |
| A player cannot be stored | The error is logged and the player enters |

## Tests

Every edge case has an automated test, except the database that cannot be reached. The registration of a command needs a
real server, so it is checked on the Docker server.
