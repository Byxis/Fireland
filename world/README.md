# world

The places of the map: safe zones, respawn, pass doors, heliport, notes, ambience and protected blocks. This module uses `core`
and `common`.

The parts move here one pull request at a time. The doors and the heliport are still in `src`, in the package `event`.

- Design: [RFC 0001, the world module](docs/rfc/0001-world-module.md)
- Diagrams: [architecture](docs/architecture.md)

## Safe zones

A region of WorldGuard whose name starts with `safe-zone_` is a safe zone.

- Nobody hurts a player who is inside, and a player inside hurts nobody. The auctions (`crazyauctions.sell`) are open only there.
- Leaving gives 30 seconds of protection, in the worlds of `safe-zones.yml`. Coming back ends it.
- WGRegionEvents only asks for a check: the real position of the player decides. Two zones that touch each other are therefore one
  place, and a disconnection is not an exit.

## Respawn

A dead player comes back to the last safe zone they visited, except if it belongs to the enemy nation. Otherwise, they come back to the
base of their nation. A zone has an arrival in `safe-zones.yml`: without it, the zone protects, but nobody comes back to life there.

The first join sends the player to the tutorial with a compass. At its end, `/safezone send <player>` sends them to a safe zone drawn
at random among those that belong to no nation.

## Notes

A right click on a `SMALL_AMETHYST_BUD` opens its text as a book, in French or in English. The French text is shown when the English
one is missing. The staff places the block in creative mode, and a window opens to write both texts. Breaking it in creative mode
deletes them, and nobody can break it in another mode.

The notes are in `world_notes`. They are read once at the start, and written at once.

## Ambience

| What | Rule |
|---|---|
| Night | From 12500 to 23000 ticks in the main world. The nightfall and the sunrise are announced |
| Blood moon | One night out of eight, when the moon is full. It is announced instead of the nightfall |
| Ambient sounds | A draw every 100 seconds, the same for everybody: 10 % by day, 30 % by night |
| Seats | A right click with an empty hand on the lower half of a staircase, less than 1.5 blocks away |
| Loot sounds | The blocks used as a container play their sound when they are opened |

The choice of `/ambientsound` is saved with the world, in `world_players`.

## Protected blocks

They exist in the worlds listed in `world.yml`, except for the staff in creative mode.

- The blocks and the families of blocks of `world.yml` do nothing on a right click, and the crafts of Minecraft are refused.
- Nothing breaks an item frame, and an iron door on the ground disappears instead of being picked up.
- The creatures of `world.yml` never appear, the silverfish are silent, the vines do not spread and the corals do not die.
- A cobweb hurts by half a point each second.

## Settings

The places are in `safe-zones.yml`, and every other value is in `world.yml`. A mistake stops the start, with the name of the wrong value. A world that is not
loaded, or an arrival outside its region, only writes a warning.

## Commands

| Command | Permission | What it does |
|---|---|---|
| `/fnote` | `fireland.note.edit` | Writes the note in front of the player |
| `/ambientsound` | `fireland.ambience.sound`, given to everybody | Turns the ambient sounds on or off |
| `/safezone send <player>` | `fireland.safezone.send` | Sends a player to a safe zone drawn at random |

## Use it from another module

```java
boolean isBloodMoon = world.isBloodMoon();
boolean canEnterBunker = world.isInSafeZone(player);
boolean canFight = !world.isSheltered(attacker) && !world.isSheltered(victim);
player.teleport(world.respawnPointOf(player));
```

## Tests

```sh
./gradlew :world:test
```

The ones of the database need Docker. The window of the notes, the look of the seats and
the regions of WorldGuard are checked on the test server.
