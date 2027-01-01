# world

The places of the map: safe zones, respawn, pass doors, heliport, notes, buried stashes, ambience and protected blocks. This
module uses `core`, `common`, `items` for the passes and the finds, and `economy` for the price of the heliport.

- Design: [RFC 0001, the world module](docs/rfc/0001-world-module.md)
- Design: [RFC 0002, the buried stashes](docs/rfc/0002-buried-stashes.md)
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

## Pass doors

A reader is a block fixed to a wall, next to an iron door. `doors.yml` gives the readers, and the worlds where they work.

- A reader opens with one exact pass, recognized by the item catalog and never used up, and with the level of the shop that sells it
  in `levels.yml`. The reader without a pass accepts an empty hand, out of combat and not infected.
- The door opens 2.5 seconds after the click, with its second leaf. A new use while it is open starts the time again.
- A door that is open when the server stops is closed first, and one that a crash left
  open is closed when its chunk loads. A reader without a door writes its position in the log.

## Heliport

The destinations, their prices and their places are in `heliport.yml`. The travel uses `Travels` of `common`: 15 seconds without moving.
The money, the combat and the infection are checked at the click, each second and at the departure. The player pays in the same tick as
the teleport, and only if the game accepted it. It is free and immediate in creative and spectator mode.

## Notes

A right click on a `SMALL_AMETHYST_BUD` opens its text as a book, in French or in English. The French text is shown when the English
one is missing. The staff places the block in creative mode, and a window opens to write both texts. Breaking it in creative mode
deletes them, and nobody can break it in another mode.

The notes are in `world_notes`. They are read once at the start, and written at once.

A note can have a name, such as `plant-1`, written in the same window. It is put in small letters, with dashes between the words. Each
reading of a named note is announced with `NoteReadEvent`, and `WorldModule.notes()` gives its text again. Two notes with the same name
are two copies of one paper. A note without a name only shows its text.

## Buried stashes

Crosses appear on the earth, at places drawn at random, and the players dig there with the item `shovel`. `stashes.yml` gives their
number in each world, the ground where they appear, and the chances of each find.

- A right click with the shovel starts 6 seconds of digging without moving. The monsters within 30 blocks hear it. The find drops on
  the ground, and the shovel wears out.
- After 3 days, a stash that nobody dug hides something better. After 5 days, it disappears.
- A find with an item that cannot be created is ignored, for example when WeaponMechanics is missing.
- A place is tried every 5 seconds until the number of the file is reached. The crosses are displays, so the map does not change.
- The resource pack draws the cross, on the item `rooted_dirt` with the custom model data 1. A player without the pack sees a flat
  patch of rooted dirt.
- The stashes are in `world_stashes`, saved with the world. `StashDugEvent` tells the other modules what was found.

## Supply drop

At 20:00, Paris time, a crate falls under a parachute on one of the places of `envoy-places.yml`, and everybody gets its
coordinates. It falls for 20 seconds from 40 blocks, then it can be opened. In the week, it is a pallet
of supplies or a stack of ammunition, at random. On Saturdays it is a bigger one, in a container. `envoy.yml` gives the time, the announcements, the level, the block and what each drop holds.

- A right click opens one inventory for everybody: players take from it and put nothing in it. It needs the level 10.
- The first player who opens it also receives the commands of the file.
- It disappears when it is empty or 15 minutes after it landed. A server that is off at 20:00 has no drop that day.
- It is saved in `world_envoy` when it appears, then with the world. The first opening saves the server at once.
- The resource pack draws the crates and the parachute on the item `barrel` with the custom model data 1 to 7.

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

The safe zones are in `safe-zones.yml`, the readers in `doors.yml`, the destinations in `heliport.yml`, the stashes in
`stashes.yml`, the supply drop in `envoy.yml` and `envoy-places.yml`, and every other value in `world.yml`. A mistake stops the start, with the name of the wrong value. A world that is not
loaded, or an arrival outside its region, only writes a warning.

## Commands

| Command | Permission | What it does |
|---|---|---|
| `/fnote` | `fireland.note.edit` | Writes the note in front of the player |
| `/stash create` | `fireland.stash.manage` | Buries a stash under the block that the staff looks at |
| `/stash near` | `fireland.stash.manage` | Gives the place of the nearest stash |
| `/envoy add`, `/envoy remove`, `/envoy list` | `fireland.envoy.manage` | Manages the places of the supply drop |
| `/envoy start [daily\|ammo\|saturday]` | `fireland.envoy.manage` | Makes a drop appear at once |
| `/ambientsound` | `fireland.ambience.sound`, given to everybody | Turns the ambient sounds on or off |
| `/safezone send <player>` | `fireland.safezone.send` | Sends a player to a safe zone drawn at random |
| `/heliport`, `/menu` | `fireland.heliport.open` | Opens the heliport anywhere |
| `/heliport open <player>` | `fireland.heliport.open` | Opens it for a player. The NPCs use it |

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
