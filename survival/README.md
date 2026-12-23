# survival

What keeps a player alive or kills them: infection, thirst, broken legs, discretion, combat and equipment. This module uses
`core`, `common` and `items`.

The parts move here one pull request at a time. The thirst, the lamp, the parachute and the compass are done. The rest is still in `src`, in the packages
`player.items` and `player.discretion`.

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

## Equipment

| Object | A right click | Limit |
|---|---|---|
| Lamp | Turns it on or off | Lasts 1000 seconds with a full battery, used only in one of the two hands |
| Parachute | Opens it until the ground, the water or a ladder. It needs two empty blocks under the player | Breaks when it lands for the 20th time. Does not open in a nest |
| Compass | Shows the position to the player and to the connected members of their faction | Once every 10 seconds |

A click on a lamp or on night vision goggles with a battery in the inventory refills them. A full one keeps the battery. What
remains of an object is hidden in the item and shown in its description, see `Durability`. Every value is in `equipment.yml`.

The module does not know the nests and the factions: the plugin links them with `EquipmentLinks`.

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
```
