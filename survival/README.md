# survival

What keeps a player alive or kills them: infection, thirst, broken legs, discretion, combat and equipment. This module uses
`core`, `common` and `items`.

The parts move here one pull request at a time. The thirst and the broken legs are done. The rest is still in `src`, in the packages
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

## Broken legs

A fall hurts 25 % more than in the vanilla game, and half of that on leaves or on wheat. Each point of damage gives 10 % of
chances to break a leg, so ten points always break it. The armor lowers the damage, not this chance. A fall in a nest stays the
vanilla one and breaks nothing.

A broken leg slows the player a lot, shakes their screen every second and shows the "Broken leg" effect. It stays until a
morphine syringe or a death. It is saved with the world, in `survival_players`.

A right click with the morphine heals oneself, or the friend that is aimed at. A healer with a broken leg comes first, unless they
sneak. The morphine is kept when there is nothing to heal.

Every value is in `injuries.yml`. The module does not know the nests: the plugin tells it who is in one.

## States of the body

The thirst and the broken leg are shown as effects of the player, with their own name and icon from the
[resource pack](../resource-pack/README.md). The infection has its effect ready in `BodyEffect`, and gets its name and icon when it
moves here.

| State | Vanilla effect used | What the module stops |
|---|---|---|
| Thirst | Unluck | |
| Infection | Infested | Its silverfish |
| Broken leg | Oozing | Its slimes |

## Use it from another module

```java
boolean isThirsty = survival.isThirsty(player.getUniqueId());
boolean isLegBroken = survival.injuries().isLegBroken(player.getUniqueId());
```

`LegBrokenEvent` tells who breaks a leg.
