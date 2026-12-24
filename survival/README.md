# survival

What keeps a player alive or kills them: infection, thirst, broken legs, discretion, combat and equipment. This module uses
`core` and `common`.

The parts move here one pull request at a time. The thirst and the combat are done. The rest is still in `src`, in the packages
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

## Combat

A player who hurts another one puts both in combat for 30 seconds, and each new hit starts the time again. A red bar shows the time
left. It counts for a blow, an arrow, a shot of WeaponMechanics and an explosion. A creature puts nobody in combat, and neither does
a player who hurts themselves.

| Leaving the server during a combat | Result |
|---|---|
| The player disconnects, or loses the connection | They die, and the last player who hit them during this combat is their killer |
| The player is kicked | They stay alive. The combat goes on, and still counts if they come back before its end |
| The server stops or restarts | They stay alive, and the combat is forgotten |

One rule, `FightRules`, says whether two players can fight. It refuses the damage in this order:

1. One of the two is in a safe zone, or protected for a moment.
2. They are in the same faction, whose friendly fire is off.
3. One of the two is below level 10. The attacker is told why, at most once every three seconds.

This module knows neither the levels, nor the factions, nor the safe zones. The plugin puts their answers together in a
`CombatPermission`. A module that protects a player adds its answer there, and never cancels a hit itself.

A refused shot of WeaponMechanics is stopped before it becomes damage, so the statistics do not count it as a hit.

The armor also protects from other damage:

| Full set | Fire, lava and hot blocks | Wither effect |
|---|---|---|
| Chainmail | −40 % | |
| Iron | | −12 % |
| Diamond | | −18 % |
| Copper | | −25 % |
| Netherite | | −30 % |

Every piece counts alone. The values are in `combat.yml` and `armor.yml`. Nothing is saved.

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
boolean isInCombat = survival.isInCombat(player.getUniqueId());
```

`CombatStartedEvent` is sent when a player enters combat.
