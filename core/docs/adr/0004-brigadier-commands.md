# ADR 0004: Brigadier commands

- Status: accepted
- Date: 2026-12-13

## Context

A command was split between `plugin.yml`, an executor and a completer. They often disagreed on permissions and arguments.

## Decision

Describe each command as a Brigadier tree, the system of Minecraft that Paper exposes, with one class per command.

## Other options

- **Keep `CommandExecutor`:** every command keeps checking its arguments by hand.
- **A command library such as Cloud:** pleasant to use, but one more dependency to follow at each Minecraft version.

## Consequences

- The game checks the arguments and completes them while the player types.
- The commands leave `plugin.yml` one by one, when their module is migrated.
- Paper still marks parts of this system as experimental, so an update can require changes.
