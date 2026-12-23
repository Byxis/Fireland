# survival

What keeps a player alive or kills them: infection, thirst, broken legs, discretion, combat and equipment. This module uses
`core`, `common` and `items`.

The parts move here one pull request at a time. The thirst and the backpacks are done. The rest is still in `src`, in
the packages `player.items` and `player.discretion`.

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

## Backpacks

A right click with the main hand opens a backpack. How many places each one has is in `backpacks.yml`.

- **The content follows the number of the backpack**, which is hidden in its item, whoever carries it. It is saved with the world,
  in `survival_backpacks`.
- A player opens a backpack only when they carry a single one, and a backpack never goes in another one.
- A filled backpack goes in no chest, except the ones of a bunker. It can always be taken out.
- A copy, for example made in creative mode, becomes a new and empty backpack when it opens.
- Fewer places in `backpacks.yml` never delete what is already inside.

An open backpack counts as filled until it closes. Its description then shows how many places are
used, and its preview shows the items as a vanilla bundle does. The preview only holds copies: they never leave the bundle, even
when it burns, and the real items are lost with it.

| Command | Permission | What it does |
|---|---|---|
| `/backpack <player> [position]` | `fireland.backpack.see` | Shows a backpack of a connected player, live, without taking anything |

The module does not know the bunkers: the plugin tells it which chests accept a filled backpack.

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
