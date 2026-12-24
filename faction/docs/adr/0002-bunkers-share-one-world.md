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
never leave the blocks of one level with the data of another. The frames, the armor stands and the displays are removed before,
otherwise each paste would add them again. The items on the ground stay. When a faction is disbanded, everything is removed from its
place.

The work is spread over the ticks, so the server never stops for it. The file is read and the chunks are loaded in the background,
for several bunkers at the same time. Then the schematics are pasted one after the other by cells of 8 x 8 x 8 blocks, during at most
10 ms of each tick. The bunker is closed meanwhile, and the players who want to enter wait and enter when it is ready. The world has
no mark for a place that is half built: if the server stops or crashes there, the next visit builds the bunker again from the start.

## Other options

- **One world for each faction:** creating or loading a world blocks the main thread, and each world has its own files and its own
  save. The players would gain nothing.
- **Copy a bunker for each visit:** the blocks are the same for everybody, so there is nothing to separate.

## Consequences

- A new skin is a set of schematics, one for each level. No code changes, only the list in `bunkers.yml`.
- With 404,000 blocks on a small machine, the longest stop is 0.2 s for a new bunker, instead of 3.5 to 5.2 s, and 0.15 s for an
  upgrade, instead of 1 s. A new bunker is ready after 5 to 6 s, an upgrade 2 s after the players left, and the first visit after a
  start 0.15 s.
- The blocks are placed without updating their neighbours, because a torch would fall before its wall is there. A schematic must
  therefore be complete, with its fences and its redstone already in the right state.
- A server that stops before the place of a disbanded faction is empty leaves it as it is. The next bunker is built over it.
- What a player would build in a bunker stays until the next upgrade or look. Building there must stay forbidden by WorldGuard.
