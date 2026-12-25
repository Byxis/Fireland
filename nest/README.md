# nest

The group expeditions, called "essaims" in the French game. This module uses `core`, `common`, `items` and
`economy`. What it needs from `faction`, `progression` and `world` is given by the plugin as functions.

- Components: [architecture](docs/architecture.md)
- Design: [RFC 0001, the nest module](docs/rfc/0001-nest-module.md)
- Decisions: [ADR 0001, one file for each nest](docs/adr/0001-one-file-for-each-nest.md)

## The files

Each nest is one file of `plugins/Fireland/nests`. The name of the file is the identifier of the nest, in small letters without
accents, numbers and dashes.

```yaml
name: { fr: Bunker de Latus, en: Latus Bunker }
icon: DEEPSLATE_BRICKS
rating: 9
open: true
cooldown: 180d
conditions:
  - { type: level, minimum: 10, who: leader }
  - { type: item, item: latus_bunker_key, who: all }
rewards: { tokens: 12, experience: 500, item: toxic_secretion, pet: fireland.pet.aberration }
key: { item: latus_bunker_key, door: -35 -6 -291 }
places:
  hall: -55.5 -6 -137.5
  entrance: { world: world, at: 32 58 574 }
signals:
  reset: -64 11 -177
  start: -61 11 -177
  solo: -58 11 -177
  difficulty: [-46 14 -217, -44 14 -217, -42 14 -217]
waves:
  bunker1:
    monster: Infecte
    amount: 10
    follows-group-size: true
    at: -56 -6 -188
    first-delay: 3
    delay: 0.5
    delay-factor: 0.9
    actions: [essaim setblock -55 11 -183 redstone_block, wait 1s, say Next room]
```

| Value | Meaning |
|---|---|
| `rating` | From 1 to 12, the skulls of the menu of the nests |
| `cooldown` | Optional. The wait after a success, instead of the one of `config.yml`, such as `30m`, `12h` or `180d` |
| `conditions` | Optional. An item is an identifier of the catalog or a material. `who` is `leader` or `all` |
| `rewards` | Each value is optional |
| `key` | Optional, for a nest with a side room. `door` is one of the two blocks of the iron door |
| `signals` | `solo` and `difficulty` are optional, because some maps do not use them |
| `first-delay`, `delay` | In seconds. `delay-factor` multiplies the delay after each monster |
| `actions` | A command of the console without slash, or a pause such as `wait 1s` |

A nest with a mistake stays closed, and the reading lists everything that is wrong at once. A missing key or signal is only a
warning.

At the first start, the plugin creates the folder with the nests it ships. If `essaim.yml` is there, its values replace the
shipped ones, except the name, the icon and the rating that it did not have. What could not be copied is listed.

## The waves

`WaveSpawner` holds every running wave and moves them forward at each tick, without any other task. A wave is stopped by
removing it, so nothing can appear afterwards.

1. The monsters appear one by one, one tick apart at least. Their number is multiplied by 0.8, 1.2, 1.6 or 2 for a group of one
   to four players, when `follows-group-size` is true.
2. A monster that is killed, that disappears or that cannot appear is counted in the same way, so a door never stays closed.
3. When nothing is left to appear or to kill, the actions run in order.

The monsters are never saved with the world, so a crash leaves none behind.

## The groups and the expeditions

The values common to all the nests are in the part `nest` of `config.yml`: the limits of time, the number of monsters, and what
each difficulty adds.

| Class | Role |
|---|---|
| `EntryRules` | Who may enter, from what is known about the player. No rule depends on the server |
| `Expedition` | The state of one group and its invited players. It keeps the nest as it was on arrival, so a file can change while a group is inside |
| `ExpeditionService` | The only class that starts, finishes and stops an expedition. Every way out cleans the nest in one method |
| `NestStatuses` | Where a player stands with a nest: the two waits, the tokens, a group inside. The notebook shows it |
| `Exits` | The way back to the entrance, with five seconds of protection |
| `Rewards` | The tokens, the experience and the trophy once a week, the pet once |

The success and its rewards are saved with the world, in the table `nest_completions` and with the tokens. After a crash, either
all of them stay or none. The pet too: `Pets` gives its permission from this table while the player is connected, and LuckPerms never
stores it.

`ExpeditionStartedEvent`, `ExpeditionWonEvent` and `ExpeditionLostEvent` tell the other modules what happened. A group that never
left the hall publishes nothing.

## The ways in and out

- `Doorway` checks the rules at the click, each second of the wait, and just before the teleport. `NestLinks` holds what the other
  modules know: the faction, the level, the fights, the blood moon and the respawn point.
- A frame opens a nest thanks to the hidden data written by `NestFrames`. An item renamed with an anvil does nothing.
- `PresenceListener` follows the members who die, disconnect or leave the world. Only a disconnection in the middle of an
  expedition kills.
- `KeyListener` opens the side room, and `ChestListener` adds the points of the difficulty to the chests of PhatLoots.
- The menus are `NestMenu` for the group, `InviteMenu`, `DifficultyMenu`, and `CalendarMenu` for the list of the nests, opened by the intendant.

## The command

`/essaim`, or `/nest`, is for the command blocks of the map and for the staff, with the permission `fireland.nest.manage`. The
table of the [RFC](docs/rfc/0001-nest-module.md#commands) lists everything. The lines used by the map never change.

- A command that changes a file reads it again at once, and lists what is still wrong. The comments of the file stay.
- A group that is inside keeps its nest until it leaves, whatever happens to the file.
- `/essaim info <nest>` shows the group, the running waves and the mistakes of the file.
- Without MythicMobs, as on a development server, the waves are empty and end at once.
