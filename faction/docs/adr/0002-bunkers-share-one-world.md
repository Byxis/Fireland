# ADR 0002: the bunkers share one world

- Status: accepted with [RFC 0001](../rfc/0001-faction-module.md)
- Date: 2026-12-23

## Context

Alexis asked whether an instance for each bunker would be better than the current system. Today, all the bunkers are in the world
`bunker`. Each faction has its own place there, 500 blocks away from the next one, and a schematic is pasted for each level and
each skin.

## Decision

Keep one world and one place for each faction. It already gives what an instance would give: nobody meets another faction, all the
bunkers can be used at the same time, and the chunks of an empty bunker are not loaded.

A place becomes free when its faction is disbanded, and the next bunker takes the lowest free place.

The world remembers which schematic stands at each place, in the same save as the blocks. At the first visit after each start of the
server, the bunker is pasted again only if it is not the one of its level and its look, or if the file changed. A crash can therefore
never leave the blocks of one level with the data of another. The frames, the armor stands and the displays are removed before, otherwise each paste would add
them again. The items on the ground stay. When a faction is disbanded, everything is removed from its place.

## Other options

- **One world for each faction:** creating or loading a world blocks the main thread, and each world has its own files and its own
  save. The players would gain nothing.
- **Copy a bunker for each visit:** the blocks are the same for everybody, so there is nothing to separate.

## Consequences

- A new skin is a set of schematics, one for each level. No code changes, only the list in `bunkers.yml`.
- The paste runs on the main thread and stops the server: about 1 s for 404,000 blocks on a small machine. It happens at the
  creation, at each upgrade and at each new look. Its time must be measured with the real schematics.
- New chunks would stop it 2 to 4 s more, so the ground of the next free place is always loaded in the background: when the server
  starts, and after each visit that uses a place.
- What a player would build in a bunker stays until the next upgrade or look. Building there must stay forbidden by WorldGuard.
