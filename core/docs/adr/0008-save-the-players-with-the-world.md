# ADR 0008: save the players with the world

- Status: accepted, completed by [ADR 0009](0009-announce-the-save-with-an-event.md)
- Date: 2026-12-14

## Context

The sessions were saved every five minutes, and Paper saved the inventories at another moment. A crash between both could
give an item back with its price, or take both away.

## Decision

`WorldSaveListener` follows the save of the first world. At that tick, Paper writes the inventories and `Sessions` takes a copy
of all the data that changed. The copy is written off the main thread. A player who leaves is saved the same way, because Paper
also writes their inventory at that moment. Data that is not loaded for each player follows
[ADR 0009](0009-announce-the-save-with-an-event.md).

What is paid with tokens cannot wait, because the payment is already final. `SessionStore.updateNow` then writes this change alone,
added to what the last save wrote. The rest of the player still waits for the world.

## Other options

- **Save each change at once:** the database would always be ahead of the inventories, so a crash would still separate them.
- **Keep our own timer:** Paper would need the same one, and nothing guarantees it.

## Consequences

- A crash brings everything back to the last save, at most five minutes before with the default settings.
- The files of Paper and the database are two systems. A crash during the few milliseconds of a save can still separate them.
- The automatic save of the players by Paper must be turned off, see the [upgrade](../../../docs/upgrade.md).
- Without `ticks-per.autosave` in `bukkit.yml`, the players are only saved when they leave.
