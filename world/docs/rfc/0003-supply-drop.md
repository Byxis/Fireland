# RFC 0003: the supply drop

- Status: draft
- Date: 2027-01-01

## Goal

Every evening, a crate falls somewhere on the map and the players race to it. It replaces CrazyEnvoys, which cannot be limited by
level.

Left out: the diplomatic mandate, which does not exist yet, and loot that follows the level of the server.

## Design

This is a new part of `world`, the package `envoy`. Every value is in `envoy.yml`.

### The evening

| Paris time | What happens |
|---|---|
| 19:55, 19:59, 19:59:50 | A message in the chat announces the drop |
| 20:00 | A place is drawn from the list, the crate starts to fall, and everybody gets its coordinates |
| 20:00:20 | The crate lands and can be opened |
| 20:15:20 | What is left disappears |

- In the week, the drop is the supplies or the ammunition, at random. On Saturday, the big drop replaces them.
- A server that is off at 20:00 has no drop that day.
- There is one drop at a time. `/envoy start` makes one fall at once, without announcement before. At 20:00, the drop of the
  evening replaces the one that is still there.

### Opening

- A right click opens an inventory of 27 places, the same one for everybody. Players take what they want and what they can carry,
  and cannot put anything in it.
- A player needs level **10**. There is no other condition today. The diplomatic mandate will be one more condition of
  the same check.
- The first player who opens it also receives the commands of the drop, run by the console, where `%player%` is their name.
- The drop disappears when it is empty, or 15 minutes after it landed.

### What it holds

A drop draws its lots from a list, with the rules of the stashes: each lot has a chance out of 100 and gives items of `items.yml`. It
may also draw one rare lot from a second list.

| Drop | Commands of the first player | Lots | Rare lot |
|---|---|---|---|
| Supplies | 5 tokens, 300 experience | 8 | 10 % of the drops |
| Ammunition | 5 tokens, 300 experience | 9 | 10 % of the drops |
| Saturday | 15 tokens, 1000 experience | 8 | always |

- Ammunition lots: cartridges, magazines and gunpowder.
- Other lots: ammunition, scrap, gunpowder, stew, water, medicine, painkillers, batteries, a weapon repair kit, or a pistol with two
  magazines.
- Rare lots: a rifle with its magazines (AK74, M16A4), or a berserker serum.
- A lot with an item that cannot be created is ignored, for example when WeaponMechanics is missing.

### The places

The places are in `envoy-places.yml`, written by the commands below and readable by hand. A place whose block is not empty at 20:00
is skipped, and another one is drawn.

| Command | What it does |
|---|---|
| `/envoy add` | Adds the block above the one that the staff looks at |
| `/envoy remove` | Removes the place nearest to the staff |
| `/envoy list` | Lists the places |
| `/envoy start [daily\|ammo\|saturday]` | Makes a drop appear at once |

They need the permission `fireland.envoy.manage`.

### What the players see

- A crate that falls under a parachute for 20 seconds, from 40 blocks.
- Once on the ground, the block of `envoy.yml`, `WARPED_ROOTS` by default, with the crate and its folded parachute drawn over it. The
  supplies are a strapped pallet, the ammunition a stack of boxes, and the Saturday drop an armoured container.
- A column of red smoke that thickens and rises to 150 blocks over 30 seconds.
- The resource pack draws all of it on the item `barrel` with the custom model data 1 to 7. A player without the pack sees barrels.
- Nobody breaks, moves or blows up the block.

### Saving

- The drop, its end, what it still holds and whether somebody opened it are in `world_envoy`.
- It is written when it appears, then with the world, like the inventories. So a crash brings back the drop and the inventories to
  the same moment.
- The first opening is followed by a save of the server at once, because the tokens are written immediately: otherwise a crash could
  give them twice.
- After a restart, a drop that was not emptied comes back to its place. Its end does not move, so nothing comes back after it.

## Edge cases

| Case | What happens |
|---|---|
| No place in the list, or none is empty | No drop, and a warning in the log |
| The drop ends while a player looks inside | The inventory closes |
| A player disconnects with an item on the cursor | `HeldItems` keeps it, as for every inventory |
| The world of the drop is not loaded | The place is skipped |
| Two players open it at the same time | Only the first one receives the commands |

## Tests

- The times of the announcements and of the drop, on a week day and on a Saturday, and across the change of summer time.
- No catch-up after a start after 20:00.
- The draw of the lots, with and without the rare one.
- The level, the first opening, the end when empty and after 15 minutes.
- Reading a wrong `envoy.yml` stops the start with the name of the value.
- The saved drop comes back with the same content and the same end.

## Open questions

None.
