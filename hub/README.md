# hub

What a player meets everywhere: the windows of the first connection, the main menu of the steward (intendant), the sidebar, the names
above the heads and the mentions of the chat. It also holds the planned restart and the commands of the staff. This module may use all
the others, and none of them uses it.

The parts move here one pull request at a time. The choice of the language, the mentions of the chat, the planned restart and the commands of the staff are done. The rest is still in `src`, in the packages
`player.intendant`, `player.scoreboard`, `fireland.statistics` and `command`.

- Design: [RFC 0001, the hub module](docs/rfc/0001-hub-module.md), [RFC 0002, the staff mode](docs/rfc/0002-staff-mode.md),
  [RFC 0003, the build mode and the map updates](docs/rfc/0003-build-mode-and-map-updates.md)
- Diagrams: [architecture](docs/architecture.md)

## Language

`/language fr`, `/language en` and `/language auto`, with the permission `fireland.language.choose`, which everyone has. `auto` follows
the language of the game, as for a player who never chose.

The choice changes the messages, the menus and the texts of the quests at once. It does not change the names of the items, because the
resource pack translates them. It is stored in `hub_players` and saved with the world.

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

## Commands of the staff

| Command | Permission | What it does |
|---|---|---|
| `/n`, `/nv`, `/nightv`, `/nightvision`, `/vision`, `/vis` | `fireland.staff.vision` | Turns the night vision on or off, without a time limit |
| `/speedfly <0.1 to 10>`, `/fs`, `/sf`, `/flyspeed` | `fireland.staff.fly` | Changes the speed of the flight. Without a number, back to 1 |
| `/rename <name>` | `fireland.staff.rename` | Renames the item in the hand, with the colors `&`. Without a name, gives back the original one |
| `/stack` | `fireland.staff.stack` | Groups the same items of the inventory, up to the size of their stack |
| Elytra | `fireland.staff.boost` | Gliding with an empty hand accelerates, and more when sneaking |
