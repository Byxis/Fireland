# hub

What a player meets everywhere: the windows of the first connection, the main menu of the steward (intendant), the sidebar, the names
above the heads and the mentions of the chat. It also holds the planned restart and the commands of the staff. This module may use all
the others, and none of them uses it.

The parts move here one pull request at a time. The mentions of the chat and the planned restart are done. The rest is still in `src`, in the packages
`player.intendant`, `player.scoreboard`, `fireland.statistics`, `command` and `event`.

- Design: [RFC 0001, the hub module](docs/rfc/0001-hub-module.md)
- Diagrams: [architecture](docs/architecture.md)

## Mentions in the chat

The name of a player in a message warns them: it is shown in color as `@Name`, and they hear a note.

- The `@` is not needed. After `@`, capital letters do not matter. Without it, they must match.
- It must be the whole name: `Bob` does not warn `Bobby`.
- `@everyone` warns everyone, with the permission `fireland.chat.everyone`. Without it, or without `@`, it is only a word.
- Only the players who receive the message are warned, with one note at most. The name of a hidden player stays a word.

## Planned restart

| Command | Permission | What it does |
|---|---|---|
| `/frestart <minutes>`, `/frs`, `/rs` | `fireland.restart.manage` | Plans a restart, from 1 to 1,440 minutes. It replaces the one already planned |
| `/frestart stop` | `fireland.restart.manage` | Cancels it |

Everyone sees a bar with the time left. It is green, then red for the last 15 seconds. A message comes at the beginning, then at the
moments of `hub.yml`. At the end, the players are disconnected and the server restarts.

The server needs a `restart-script` to start again, see [Upgrade to version 6](../docs/upgrade.md#planned-restart).
