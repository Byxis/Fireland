# hub

What a player meets everywhere: the windows of the first connection, the main menu of the steward (intendant), the sidebar, the names
above the heads and the mentions of the chat. It also holds the planned restart and the commands of the staff. This module may use all
the others, and none of them uses it.

The parts move here one pull request at a time. The planned restart is done. The rest is still in `src`, in the packages
`player.intendant`, `player.scoreboard`, `fireland.statistics`, `command` and `event`.

- Design: [RFC 0001, the hub module](docs/rfc/0001-hub-module.md), [RFC 0002, the staff mode](docs/rfc/0002-staff-mode.md), a draft
- Diagrams: [architecture](docs/architecture.md)

## Planned restart

| Command | Permission | What it does |
|---|---|---|
| `/frestart <minutes>`, `/frs`, `/rs` | `fireland.restart.manage` | Plans a restart, from 1 to 1,440 minutes. It replaces the one already planned |
| `/frestart stop` | `fireland.restart.manage` | Cancels it |

Everyone sees a bar with the time left. It is green, then red for the last 15 seconds. A message comes at the beginning, then at the
moments of `hub.yml`. At the end, the players are disconnected and the server restarts.

The server needs a `restart-script` to start again, see [Upgrade to version 6](../docs/upgrade.md#planned-restart).
