# RFC 0002: buried stashes

- Status: draft
- Date: 2026-12-24

## Goal

Give a reason to walk outside the cities. Small mounds of loose earth appear in nature, and a player who has a shovel digs them. Most of
the time they find junk, sometimes something useful, and rarely a weapon with its ammunition.

Left out: the players never bury anything themselves, and a stash is never announced or shown on a map.

## Design

This is a new part of `world`, the package `stash`. The values below are recommendations, and all of them are in `stashes.yml`.

### Where the stashes are

- Each world of the file has a number of stashes, the same ones for everybody: **150** in a square of 6000 blocks.
- When one is missing, the game tries a random place every 10 seconds. It is accepted when:
  - the 5 by 5 blocks around it are natural ground (grass, dirt, sand, gravel...), under the sky or under leaves, and almost flat;
  - it is outside the safe zones, and more than 100 blocks away from another stash;
  - no player is less than 64 blocks away, so nobody sees it appear.
- A place that was never generated is refused. The map is not changed: the mound is a display, not a block.

A player sees a mound within about 48 blocks on each side of their way. With 150 stashes on 36 km², they meet one every 2.5 km of straight
line, which is about 7 minutes of running. Nobody can wait for one at a known place, because the next one appears elsewhere.

### Digging

1. A right click on the mound with the shovel starts the digging. Without the shovel, a message tells that it is needed.
2. The player stays in place with the shovel in hand for **6 seconds**. The arm moves, the earth flies, and everybody around hears it.
3. The mound disappears and what it hid jumps out on the ground. Anyone can pick it up.
4. The shovel wears out: it breaks after **20** stashes.

Moving, changing the item in hand, dying or leaving stops the digging, and the stash stays. Only one player digs a stash at a time.

The catalog has no shovel today. This part adds the item `shovel`, an iron shovel of Minecraft that never makes a path in the grass.
PhatLoots or a shop has to give it.

### What they hide

One draw for each stash, made at the end of the digging:

| Find | Chance |
|---|---|
| Junk without any use: an old bone, a broken watch, a marble, a gold tooth, a lost button, a pebble that is only a pebble | 60 % |
| A small help: scrap, gunpowder, a battery, a can, a bottle of water | 33 % |
| Some cartridges | 4 % |
| A small pistol with two magazines: Makarov, Colt 1911 or CZ52 | 3 % |

At 8 stashes an hour, a player who does nothing else finds a pistol every 4 hours. The strong weapons stay in the dangerous places.

### Crash

The places are saved with the world, in the table `world_stashes`, on `PlayerDataSaveEvent`. After a crash, the items on the ground, the
inventories, the shovel and the stashes go back to the same moment: a stash dug after the save is there again, and what it gave is not.

### Statistics

`StashDugEvent` carries the player and the find. The statistics record it, with its place.

### Commands

| Command | What it does |
|---|---|
| `/stash create` | Puts a stash on the block that the staff member looks at |
| `/stash near` | Gives the place of the nearest stash |

Both need `fireland.stash.manage`.

## Edge cases

- **An item of WeaponMechanics cannot be created:** the draw ignores the finds that need it.
- **The ground of a stash changed:** the mound stays at its place, and can still be dug.
- **A world is removed from the file:** its stashes are forgotten.
- **The number is lowered:** no new stash appears until enough of them are dug.
- **The server stops during a digging:** nothing is given, and the stash is saved.

## Tests

- The place: each reason to refuse it, and the accepted one.
- The digging: the end, each interruption, a second player, the missing shovel, the wear.
- The draw: the chances, and the finds that cannot be created.
- The save: the stashes come back as they were at the last save.
- With the bots, on a real server: a complete digging, and a crash after it.

## Open questions

1. Does a shovel already exist on the server, or is the new one right? Where do the players find it?
2. Are 150 stashes, 6 seconds and 20 uses right?
3. Are 3 % of weapons, only small pistols, right?
4. Which junk items? The list above is a proposal, and each one can have its own texture later.
5. Is the grass of the parks in the cities also "nature"? Here, yes.
6. Should the digging attract the zombies nearby? Here, no.
