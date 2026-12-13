# ADR 0001: game values in configuration files

- Status: proposed, accepted with [RFC 0001](../rfc/0001-progression-module.md)
- Date: 2026-12-13

## Context

The experience of each zombie and the reward of each level are written in the code. Alexis wants to add zombies and change the
balance without a new version of the plugin.

## Decision

The values of the game are in YAML files, one for each subject. They are read when the plugin starts and turned into checked
objects. A mistake stops the start.

## Other options

- **The database:** it can change while the server runs, but it cannot be read again in Git, compared or undone easily.
- **Keep the old values when a line is wrong:** the server always starts, but nobody sees the mistake.

## Consequences

- The shipped files are in Git, so each change of balance has a date and a reason.
- The files of the server are not replaced by an update. A new value is added with its default, as for the messages.
- Changing a value needs a restart of the server.
