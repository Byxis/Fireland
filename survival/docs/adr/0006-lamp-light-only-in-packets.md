# ADR 0006: light of the lamps only in packets

- Status: accepted with this change
- Date: 2026-12-24

## Context

A lamp that is on should light what its holder looks at, without a mod, and without changing the map or the spawn of the monsters. The
light must follow the eyes without jumping.

## Decision

The game has an invisible block that gives light. Ten times a second, the server finds where the holder looks and tells the
games of the players around that there are such blocks along the beam. The world never contains them. When a light moves away, the
server sends the real block of this place again.

The beam is made of four lights at most: 7, 9 and 11 at a ninth, a third and three fifths of the range, then 13 where it stops. A wall
stops it, and the last light is then in front of this wall, so the brightness changes little when the holder turns their head.

Each player sees the 8 closest lamps at most. With 100 lamps in the same place, each update took 16 ms of the main thread without this
limit, and 7 ms with it. In groups of five, 100 lamps take 4 ms. There is one update every two ticks.

A light only takes the place of air or still water, never of a plant.

## Other options

- **One light at the end of the beam:** the ground between the holder and this light stays black.
- **Lights that fade in and out:** tried in game. The lights change place so often that they never reach their brightness, and
  the whole room blinks.
- **Real blocks in the world:** the map would be saved with them after a crash, and the monsters would no longer spawn there.
- **Night vision:** it lights the whole screen, and is already the effect of the goggles.

## Consequences

- The light spreads in all directions around each point, as the one of a torch. It is not a cone with a sharp edge.
- The light follows the eyes with the delay of the connection.
- When a real light changes in the same place, or when a player has just joined, the light of a lamp that does not move can be missing
  until its holder moves.
