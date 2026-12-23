# survival

What keeps a player alive or kills them: infection, thirst, broken legs, discretion, combat and equipment. This module uses
`core`, `common` and `items`.

The parts move here one pull request at a time. The thirst and the stealth are done. The rest is still in `src`, in
the package `player.items`.

- Design: [RFC 0001, the survival module](docs/rfc/0001-survival-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions: [ADR 0001, rules apart from the game](docs/adr/0001-rules-apart-from-the-game.md),
  [ADR 0002, states shown as vanilla effects](docs/adr/0002-states-shown-as-vanilla-effects.md)

## Thirst

The gauge goes from 0 to 100 and is shown in the experience bar. Every two seconds, a player in survival or adventure mode
loses 0.05 when walking, 0.2 when running, swimming or climbing, and 0.4 when doing it in the air. Standing still costs nothing.

| Level | Effect |
|---|---|
| 30 or less | No sprint, the health no longer comes back, and the "Thirst" effect is shown |
| 0 | Slowness and one damage every two seconds, never the last one, and a reminder every twenty seconds |

| Water | Thirst | Effects |
|---|---|---|
| Clean: a full cauldron, which never empties, or a free purification | +35 | |
| Dirty: any other water | +10 | Slowness and hunger for a minute, one chance in two of Wither, 5 % of the first infection |

The permissions `fireland.thirst.1`, `.2` and `.3` purify a bottle for free every 45, 30 or 15 minutes. The date of the next
one is saved, so a restart keeps it. A death fills the gauge.

Every value is in `thirst.yml`. The thirst is saved with the world, in `survival_players`.

| Command | Permission | What it does |
|---|---|---|
| `/thirst <player> <amount>` | `fireland.thirst.set` | Changes the thirst of a connected player |

While a player cannot sprint, their hunger bar shows three drumsticks at most. Their real hunger does not change: this is how
the game of the player is told to refuse the sprint, see [ADR 0002](docs/adr/0002-states-shown-as-vanilla-effects.md).

## Stealth

The stealth goes from 0 to 100 and is shown on the right of the screen. The higher it is, the closer a monster must be to notice
the player: 51 blocks when they sprint, 7 when they walk, 1 when they sneak, never when they do nothing.

| Situation | Effect on the stealth |
|---|---|
| Moving | −30, or −10 when sneaking |
| Sprinting, swimming or climbing | −50 more |
| Not on the ground, also in water | −20 |
| Eating or drinking | −15 for 1.5 seconds |
| Holding a lamp that is on | −20 |
| Camouflage in season | Helmet +10, chestplate +20, leggings +15, boots +5. Half of it when a piece is missing or out of season |

- **Monsters:** the hostile creatures of vanilla, the iron golems and the wild wolves. A creature of MythicMobs follows the vanilla
  creature that it is made from. A monster always answers the player who hits it.
- **Seasons:** the ghillie suit hides in spring, summer and autumn, and the snow one in winter. Out of season, a suit hides nothing.
  The staff chooses the season with `/season`, and `stealth.yml` holds the seasons of each suit. The season is saved with the main
  world, and is summer at first.
- **Shots:** a firearm brings the monsters from 100 blocks. With a silencer, with the AS VAL and with the crossbow, from 20. For 10 seconds, every monster notices the
  shooter, whatever they do. A monster that hunts a closer player keeps its prey.

| Command | Permission | What it does |
|---|---|---|
| `/season` | `fireland.season.set` | Shows the season |
| `/season <spring, summer, autumn or winter>` | `fireland.season.set` | Changes it |

Every value is in `stealth.yml`. The score is calculated when it is needed, never saved.

## States of the body

The thirst is shown as an effect of the player, with its own name and icon from the
[resource pack](../resource-pack/README.md). The infection and the broken leg have their effect ready in `BodyEffect`, and get
their name and icon when they move here.

| State | Vanilla effect used | What the module stops |
|---|---|---|
| Thirst | Unluck | |
| Infection | Infested | Its silverfish |
| Broken leg | Oozing | Its slimes |

## Use it from another module

```java
boolean isThirsty = survival.isThirsty(player.getUniqueId());
Stealth stealth = survival.stealthOf(player);
```
