# ADR 0001: rules apart from the game

- Status: proposed, accepted with [RFC 0001](../rfc/0001-survival-module.md)
- Date: 2026-12-13

## Context

Several bugs of the current code are mistakes in a calculation: an inverted test for the infection, the wrong value for iron
boots, a chainmail where only the helmet counts. They are hidden between the sounds, the particles and the messages, and no test
can reach them.

## Decision

Each part separates its rules from the game. The rules are plain Java classes that receive numbers, the dice and the clock, and
return a result. The listeners read the game, ask the rules and apply the result.

## Other options

- **Test everything through a fake server:** closer to the game, but slower, and the fake server does not know MythicMobs or
  WeaponMechanics.
- **Keep it together:** fewer classes, but the same bugs would come back unseen.

## Consequences

- The rules can be read and checked against the features document, line by line.
- There are more small classes.
- A listener can still be wrong, so each part is also tried once in game.
