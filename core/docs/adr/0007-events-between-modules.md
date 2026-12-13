# ADR 0007: events between modules

- Status: proposed, accepted with [RFC 0002](../rfc/0002-sessions-menus-permissions-events.md)
- Date: 2026-12-13

## Context

In the old code, almost every package calls almost every other one. A change of money, for example, must know the scoreboard,
the quests and the statistics.

## Decision

A module announces facts with custom Bukkit events. It calls another module directly only when it needs the answer, and only in
the direction the architecture allows.

## Other options

- **Direct calls everywhere:** easy to follow, but the lower module must know every module that reacts to it.
- **Our own event bus:** we would rewrite what Paper already gives, without its priorities and its error handling.

## Consequences

- A new reaction is a new listener. The module that publishes does not change.
- Tests can check a service alone, by looking at the events it publishes.
- Reading the code is less direct: to know what follows an event, search for its listeners.
- The order of listeners is not a tool. If an order matters, it is one action and belongs in one service.
