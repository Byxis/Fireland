# ADR 0002: the borders of the zones are drawn with displays

- Status: proposed
- Date: 2026-12-26

## Context

The builders want to see where a zone starts and what its state is, without marking it with wool. A zone is still created before the work:
finding the zones from the changed blocks was refused. The borders must not annoy a builder, and must never reach the real map.

## Decision

Each builder has their own borders, made of displays that the others do not see. A corner has a thin post of 96 blocks around the ground. A side has a
see-through wall of 3 blocks on the ground under the builder, which is the background of an empty text, once for each face. Four times per
second, only the pieces that changed are drawn again. A choice kept in the data of the player hides them.

## Other options

- Particles: they blink, and a long side needs thousands of them.
- Blocks sent to the client only: they hide the build, and WorldEdit and Axiom would show them wrong.
- A post over the whole height of the world: the game gives the color of the fog to a display whose ends are far away, so every post was grey.
- A wall over the whole height: it colors the whole screen of a builder who stands close.
- The vanilla world border: only one for each player, always a square.

## Consequences

- The displays are not persistent and have a mark, so neither a save nor an update takes them.
- Only the pieces in loaded chunks are drawn, within 64 blocks for a zone and 48 blocks for a wall.
- A builder in front of four zones has about fifty displays.
