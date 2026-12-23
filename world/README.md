# world

The places of the map: safe zones, respawn, pass doors, heliport, notes, ambience and protected blocks. This module uses `core`
and `common`.

The parts move here one pull request at a time. The notes, the ambience and the protected blocks are done. The safe zones, the
respawn, the doors and the heliport are still in `src`, in the packages `event` and `player`.

- Design: [RFC 0001, the world module](docs/rfc/0001-world-module.md)
- Diagrams: [architecture](docs/architecture.md)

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

Every value is in `world.yml`. A mistake stops the start, with the name of the wrong value. A world that is not loaded only writes a
warning.

## Commands

| Command | Permission | What it does |
|---|---|---|
| `/fnote` | `fireland.note.edit` | Writes the note in front of the player |
| `/ambientsound` | `fireland.ambience.sound`, given to everybody | Turns the ambient sounds on or off |

## Use it from another module

```java
boolean isBloodMoon = world.isBloodMoon();
```

## Tests

```sh
./gradlew :world:test
```

The ones of the database need Docker. The window of the notes and the look of the seats are checked on the test server.
