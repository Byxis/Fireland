# ADR 0004: phantoms only in packets

- Status: accepted with this change
- Date: 2026-12-24

## Context

An infected player sees a creature that does not exist. It must never hurt, stop a shot, attract a monster or block the
construction of someone else.

## Decision

The creature never enters the world. The server only takes a number for it, and sends the packets of its appearance, of its head
and of its end to one player, with ProtocolLib. The plugin already needs ProtocolLib.

The game of that player believes in the creature, and would let it take a blow meant for a real target. It therefore appears at 10
blocks or more, and vanishes when the player comes within 7 blocks.

## Other options

- **A real creature hidden from the others:** no packet to write, but the shots of everybody would hit it, and nobody could place a
  block there.
- **A display with a model:** it stops nothing and needs no packet, but it needs a texture and an animation to look alive.

## Consequences

- An update of the game can change these packets. The bots of `server-tests` check that the creature appears.
- The creature is one of the game, without the equipment or the model of a creature of MythicMobs.
