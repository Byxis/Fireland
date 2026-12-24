# ADR 0009: announce the save with an event

- Status: accepted, completes [ADR 0008](0008-save-the-players-with-the-world.md). Since
  [ADR 0010](0010-one-save-for-everyone.md), the event never concerns one player alone
- Date: 2026-12-23

## Context

The money, the won tokens and the chests of the banks are not loaded for each player, so they are not in a `SessionStore`. They
implemented `SavedWithWorld`, an interface of `core`, and were added by hand to `Sessions`, which called them one by one.

## Decision

`Sessions` publishes `PlayerDataSaveEvent` in the same tick as the inventories, right after its own stores. The event has the
player who leaves, or nobody when the world is saved and every player with it. A module that keeps other data listens to it.
`SavedWithWorld` is removed.

The name follows `WorldSaveEvent` of Paper, and not the past of our other events, because the save is happening: a listener
takes its copy before it returns.

## Other options

- **Keep the interface:** it works, but it is a second way to react to a fact, beside the events of
  [ADR 0007](0007-events-between-modules.md).
- **Two events, one for the world and one for a player:** every module would need two listeners for the same work.
- **Let each module listen to `WorldSaveEvent` and `PlayerQuitEvent`:** each one would have to find the main world and the right
  moment again.

## Consequences

- A new module joins the save with a listener, and `core` does not change.
- The guarantee is the same: Paper runs every listener at once, in the tick that saves the inventories.
- If one listener fails, Paper logs the error and the other modules are still saved.
- Paper sends no event to a plugin that stops, so a module still saves this data itself in its `stop`.
