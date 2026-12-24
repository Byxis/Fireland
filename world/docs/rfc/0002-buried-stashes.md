# RFC 0002: buried stashes

- Status: draft
- Date: 2026-12-24

## Goal

Give a reason to walk outside the buildings. Crosses appear on the earth at random places, and a player who has a shovel digs there. Most
of the time they find junk, sometimes something useful, and rarely a weapon with its ammunition.

Left out: the players never bury anything themselves, and a stash is never announced or shown on a map.

## Design

This is a new part of `world`, the package `stash`. Every value is in `stashes.yml`.

### Where the stashes are

- A stash is a cross of red paint on the ground, drawn by the resource pack. It is a display, not a block, so the map is not changed.
- Each world of the file has a number of stashes, the same ones for everybody: **300** in a square of 6000 blocks.
- When one is missing, the game tries a random place every 5 seconds. It is accepted when:
  - the 5 by 5 blocks around it are earth, under the sky or under leaves, and almost flat. The parks of the cities count too;
  - no plant hides it;
  - it is outside the safe zones, and more than 100 blocks away from another stash;
  - no player is less than 64 blocks away, so nobody sees it appear.
- A place that was never generated is refused.

A flat cross is seen within about 24 blocks on each side of the way. With 300 stashes on 36 km², a player meets one every 2.5 km of
straight line, which is about 7 minutes of running. Nobody can wait for one at a known place, because the next one appears elsewhere.

### Age

| Age, in real days | What happens |
|---|---|
| 0 to 3 | An ordinary stash |
| 3 to 5 | The stash hides something better, but looks the same |
| 5 | It disappears, and another one appears elsewhere |

The days also pass when the server is off.

### Digging

1. A right click on the cross with the shovel starts the digging. Without the shovel, a message tells that it is needed.
2. The monsters within **30** blocks hear the start and come, as they do with a shot from 100 blocks.
3. The player stays in place with the shovel in hand for **6 seconds**. The arm moves, the earth flies, and everybody around hears it.
4. The cross disappears and what it hid jumps out on the ground. Anyone can pick it up.
5. The shovel wears out: it breaks after **20** stashes.

Moving, changing the item in hand, dying or leaving stops the digging, and the stash stays. Only one player digs a stash at a time.

The catalog has no shovel today. This part adds the item `shovel`, an iron shovel of Minecraft that never makes a path in the grass. It is
found in the loots of PhatLoots and sold in a shop. The shop comes with the `trade` module.

### What they hide

One draw by chances for each stash, made at the end of the digging. The file has one table for the ordinary stashes and one for the old
ones:

| Find | Ordinary | Old |
|---|---|---|
| Junk without any use: an old bone, a broken watch, a marble, a gold tooth, a lost button, a pebble that is only a pebble | 60 % | 18 % |
| A small help: scrap, gunpowder, a battery, a can, a bottle of water. The amounts double in an old stash | 33 % | 42 % |
| Some cartridges | 4 % | 22 % |
| A small pistol with two magazines: Makarov, Colt 1911 or CZ52 | 3 % | 18 % |

### Crash

The stashes and their dates are saved with the world, in the table `world_stashes`, on `PlayerDataSaveEvent`. After a crash, the items on
the ground, the inventories, the shovel and the stashes go back to the same moment: a stash dug after the save is there again, and what it
gave is not.

### Statistics

`StashDugEvent` carries the player and the find. The statistics record it, with its place.

### Commands

| Command | What it does |
|---|---|
| `/stash create` | Buries a stash under the block that the staff member looks at |
| `/stash near` | Gives the place of the nearest stash |

Both need `fireland.stash.manage`.

## Edge cases

- **An item of WeaponMechanics cannot be created:** the draw ignores the finds that need it.
- **The ground of a stash changed:** the cross stays at its place, and can still be dug.
- **A world is removed from the file, or its number is lowered:** the stashes stay until they are dug or too old, and no new one appears.
- **A stash becomes too old during its digging:** it disappears, and the digging stops.
- **The server stops during a digging:** nothing is given, and the stash is saved.

## Tests

- The place: each reason to refuse it, and the accepted one.
- The digging: the end, each interruption, a second player, the missing shovel, the wear, the noise.
- The age: ordinary, old, disappeared, and kept after a restart.
- The draw: the chances, and the finds that cannot be created.
- The save: the stashes come back as they were at the last save.
- With the bots, on a real server: a complete digging, a monster that hears it, and a crash after it.

## Decisions

Taken by the maintainer on 2026-12-24:

- The shovel is created, sold in a shop and found in loot.
- The stash is a cross of red paint on the ground, chosen among three drawings, in earth only, at random places, also in the parks.
- A stash that nobody digs for several days is worth more, then disappears.
- The content follows chances, as a table of PhatLoots does.
- The digging makes noise.

## Open questions

1. The number of stashes, the days, the chances and the distance of the noise are recommendations, to adjust after the first tests.
2. The junk items are a proposal. Each one can have its own texture later.
