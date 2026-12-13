# ADR 0005: known players in memory

- Status: accepted
- Date: 2026-12-13

## Context

Finding a player who is not connected asked Mojang and blocked the server while waiting. Joining also ran SQL on the main thread.

## Decision

Load the identifier and the name of every known player when the plugin starts, and keep them in memory. Store a player during
the connection, before they enter the world.

## Other options

- **Ask the database at each search:** every caller has to wait for an answer, including the completion of a command.
- **Store the player after they enter:** other tables refer to the `players` table and could be written first.

## Consequences

- A search is immediate, and can be used for completion.
- Memory grows with the number of players. The current few hundred players are negligible.
- A player who never joined cannot be found.
