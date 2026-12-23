# ADR 0010: one save for everyone

- Status: accepted, completes [ADR 0008](0008-save-the-players-with-the-world.md)
- Date: 2026-12-23

## Context

A crash must never copy or lose anything: either everything goes back to the same moment, or nothing does. Two cases broke this
rule.

- **A player who leaves was saved alone.** Boris pays Anna, Anna leaves, the server crashes. Anna keeps the money, and Boris has
  it back. The same happened with an item given to her, with a treasury and with a bounty.
- **Paper writes the chunks on its own.** At the save of a world, Paper announces `WorldSaveEvent` but writes each chunk later, at
  its own time, or when it unloads. An item put in a chest could be in the chest and in the inventory after a crash.

## Decision

There is only one save, and it is always complete. In the same tick, `WorldSaveListener` writes the changed chunks of every world, the
inventory of every connected player and the data of every module. It runs:

- when the server saves its main world, every five minutes by default;
- at the end of the tick when any player leaves, because Paper writes the inventory of this player at that moment and it cannot be
  delayed. The departures of one tick, such as those of a planned restart, share one save;
- when the server stops, before the database closes.

`PlayerDataSaveEvent` therefore always means "save everything". Its player is deprecated and never present.

Between two saves, Paper must write no chunk. Two settings of the [upgrade](../../../docs/upgrade.md) do it: the chunks are not
saved one by one, and a chunk stays in memory longer than the time between two saves.

## Other options

- **Save nothing when a player leaves, and wait for the world:** Paper always writes the inventory, except with a setting that
  forbids every save of the players.
- **Save only the players linked by an exchange:** every module would have to declare its exchanges, and an item on the ground has no
  owner.
- **Restore a copy of the whole server after a crash:** the strongest guarantee, but it depends on the disk of the host.

## Consequences

- After a crash, the money, the bank, the quests, the inventories and the chests go back to the same moment.
- Each departure costs a complete save. Only what changed is written, but its duration must be measured on the real map.
- The files of Paper and the database are still two systems. A crash during the few milliseconds of a save, or between a departure and the end of its tick, can separate them.
- The kept chunks use more memory.
- What is paid with tokens and saved at once, such as a skin, is kept after a crash with its payment.
