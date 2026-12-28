# ADR 0003: a boss counts at the victory of its nest

- Status: accepted
- Date: 2026-12-28

## Context

A group fights the boss of a nest together, and only one of them hits last. Several bosses also leave the game without dying: a skill of
MythicMobs removes them when their health is almost empty, so no death is announced.

## Decision

- A boss counts one for each member of the group who is inside at the victory of its nest (Alexis, 2026-12-28). On the map of the server,
  the death of each boss is what wins its nest.
- In `notebook.yml`, a creature with a `nest` is a boss. Its last hit counts nothing, so nobody counts twice.
- Without `nest`, the creature counts for the player who hits last, as the other creatures do.

## Other options

- Listen to the death of the boss: the bosses that are removed would never count.
- Count the last hit only: the other members of the group would not get the page.

## Consequences

- A boss killed outside of its nest, such as one that the staff makes appear, counts for nobody.
- A boss that dies during an expedition that is lost afterwards does not count.
