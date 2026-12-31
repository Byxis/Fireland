# survival

What keeps a player alive or kills them: infection, thirst, broken legs, discretion, combat and equipment. This module uses
`core`, `common` and `items`.

Every part of the design is here.

- Design: [RFC 0001, the survival module](docs/rfc/0001-survival-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions: [ADR 0001, rules apart from the game](docs/adr/0001-rules-apart-from-the-game.md),
  [ADR 0002, states shown as vanilla effects](docs/adr/0002-states-shown-as-vanilla-effects.md),
  [ADR 0003, gas mask drawn by the game](docs/adr/0003-gas-mask-drawn-by-the-game.md),
  [ADR 0004, phantoms only in packets](docs/adr/0004-phantoms-only-in-packets.md),
  [ADR 0005, screen effects in unused slots](docs/adr/0005-screen-effects-in-unused-slots.md),
  [ADR 0006, light of the lamps only in packets](docs/adr/0006-lamp-light-only-in-packets.md)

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

The bar belongs to the thirst, so the experience of the game is off: deaths and blocks give none, an orb from anywhere else
disappears when a player touches it, and the level stays at 0. The anvil and the enchanting table, which cost levels, cannot be
used in survival. The levels of Fireland are not concerned.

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
`CombatPermission`, given with `SurvivalLinks`. A module that protects a player adds its answer there, and never cancels a hit itself.

A refused shot of WeaponMechanics is stopped before it becomes damage, so the statistics do not count it as a hit.

A player has three firearms at most in the hotbar and in the left hand together. One more goes to the rest of the inventory, with a
message, however it came. When the inventory is full, it takes the place of another item, which comes to the hotbar. A melee weapon
and a grenade do not count, and the staff in creative mode has no limit.

The armor also protects from other damage:

| Full set | Fire, lava and hot blocks | Wither effect |
|---|---|---|
| Chainmail | −40 % | |
| Iron | | −12 % |
| Diamond | | −18 % |
| Copper | | −25 % |
| Netherite | | −30 % |

Every piece counts alone. The values are in `combat.yml` and `armor.yml`. Nothing is saved.

## Equipment

| Object | A right click | Limit |
|---|---|---|
| Lamp | Turns it on or off | Lasts 1000 seconds with a full battery, used only in one of the two hands |
| Parachute | Opens it until the ground, the water or a ladder. It needs two empty blocks under the player | Breaks when it lands for the 20th time. Does not open in a nest |
| Compass | Shows the position to the player and to the connected members of their faction | Once every 10 seconds |
| Repair kit | Repairs every weapon of the inventory, with the command `wm repair` of WeaponMechanics typed by the console | One kit each time |

A lamp that is on lights where its holder looks, up to 20 blocks, and stops at the first wall. Every player within 64 blocks sees this
light, except the light of a hidden player. In a crowd, each player only sees the 8 closest lamps. It only exists in their games: it never changes the map, the monsters or the
light of a place that is already brighter. See [ADR 0006](docs/adr/0006-lamp-light-only-in-packets.md).

A click on a lamp or on night vision goggles with a battery in the inventory refills them. A full one keeps the battery. What
remains of an object is hidden in the item and shown in its description, see `Durability`. Every value is in `equipment.yml`.

The module does not know the nests and the factions: the plugin links them with `SurvivalLinks`.

## Backpacks

A right click with the main hand opens a backpack. How many places each one has is in `backpacks.yml`.

- **The content follows the number of the backpack**, which is hidden in its item, whoever carries it. It is saved with the world,
  in `survival_backpacks`.
- A player can carry one belt and one other backpack. With two of the same kind, none of these two opens. A backpack never goes
  in another one.
- **Belts:** the pouch and the satchel only accept ammunition, which means the magazines and the bullets of `items.yml`. What they
  held before this rule can be taken out, but not put back. The list is `ammunition-only` in `backpacks.yml`.
- A filled backpack goes in no chest, except the ones of a bunker. It can always be taken out.
- A copy, for example made in creative mode, becomes a new and empty backpack when it opens.
- Fewer places in `backpacks.yml` never delete what is already inside.

An open backpack counts as filled until it closes. Its description then shows how many places are
used, and its preview shows the items as a vanilla bundle does. The preview only holds copies: they never leave the bundle, even
when it burns, and the real items are lost with it.

| Command | Permission | What it does |
|---|---|---|
| `/backpack <player> [position]` | `fireland.backpack.see` | Shows a backpack of a connected player, live, without taking anything |

The module does not know the bunkers: the plugin links them with `SurvivalLinks`.

## Infection

An infection hurts every five seconds, never the last points, and kills at its end. Its time continues while the player is away. Who
comes back too late still has one minute, once for each infection.

| Infection | Death after | Damage | Effects | Given by | Creature at the death |
|---|---|---|---|---|---|
| Primary | 5 min | 1 | None | Infecte, dirty water | Infecte |
| Bubonic | 5 min | 1 | Weakness, poison | Exploseur, Hurleur, Putrifieur | Putrifieur |
| Keratinic | 4 min | 2 | Slowness, mining fatigue | Blinde, Malabar | Blinde |
| Necrophagic | 3 min | 2 | Weakness, hunger, blindness | Vautour | Vautour |
| Mycelial | 4 min | 3 | Poison, blindness, nausea | Mycoris, Rejeton, Chimere, spores | Mycoris |
| Brutal | 2 min | 4 | Wither, slowness, blindness | Failed serum, vaccine on a mycelial infection | Malabar |

Each hit has 33 % of chances to infect, reduced by the armor. A hit with bare hands exposes both players to the infection of the
other. The values are in `infections.yml` and `armor.yml`. The infection is saved with the world, in `survival_players`.

| Remedy | Effect |
|---|---|
| Antidote syringe | Heals everything except the mycelial infection |
| Antifungal syringe | Heals only the mycelial infection |
| Vaccine | Ten minutes of immunity. An infected player gets the next infection of the table instead, and the brutal one does not change |
| Berserker serum | One chance in four of a great strength, otherwise the brutal infection. Kills an infected player |
| Combat stimulant | Speed for two minutes and regeneration II for ten seconds. Another one starts both again |

A right click uses a remedy on oneself, or on the friend that is aimed at. A healer whom the syringe would heal comes first, unless
they sneak. A remedy that would do nothing is kept.

| Command | Permission | What it does |
|---|---|---|
| `/infection give <player> <kind>` | `fireland.infection.give` | Infects, even an immune player |
| `/infection cure <player>` | `fireland.infection.cure` | Heals |

## Hallucinations

From 40 % of an infection, the player imagines things, more and more often. Nobody else sees or hears them.

| Hallucination | What the player notices | It ends |
|---|---|---|
| Footsteps, two times in three | Someone walks behind them and comes closer, with the sound of the ground | After ten steps, before it reaches them, or when they turn around |
| A creature, one time in three | A zombie growls 10 to 18 blocks away, on a side of the screen, and stares at them | After four seconds, or when they come within 7 blocks |

- **Never real:** the creature is not in the world, so it hurts nobody and stops no shot. It vanishes before the player can touch it,
  so it never takes the place of a real target. See [ADR 0004](docs/adr/0004-phantoms-only-in-packets.md).
- **How often:** every five seconds, 10 % of chances at 40 % of the infection, and up to 35 % just before the death. Never two at once.
- **In a small room:** when no place is in sight, the player hears footsteps instead of seeing the creature.

A remedy ends them at once. The values, and the choice to turn them off, are in the part `hallucinations` of `infections.yml`.

## Spores and masks

A spore blossom within 10 blocks, and up to 20 blocks above, hurts by 1 every second and exposes to the mycelial infection. A
closed roof stops the spores.

- **Gas mask:** stops the spores, the poison, the blindness and the nausea, and loses 0.2 % for each damage it stops. It does not
  stop the effects of an infection.
- **Netherite helmet:** protects as a gas mask, and never wears out.
- **Night vision goggles:** last about 33 minutes. A click with a battery on them in the inventory recharges them.

A right click exchanges a mask with the helmet.

The gas mask also shows its edge around the screen of the player who wears it. The glass cracks at 75, 50 and 25 %, and turns green
at 0 %, when the mask protects no more. The images are in the [resource pack](../resource-pack/README.md): a player who did not load
it sees nothing, see [ADR 0003](docs/adr/0003-gas-mask-drawn-by-the-game.md).

## Effects on the screen

| Effect | When | What the player notices |
|---|---|---|
| Smoke | They breathe spores without a gas mask, even already infected | A green smoke that moves around the screen, until one second and a half after the last breath |
| Blood | They lose 3 hearts within one second, or 5 for a lot of blood | Blood on the edges, which fades in three seconds |
| Shock | An explosion hurts them, or takes 3 hearts for the strongest one | A white veil that breaks up in one second or one second and a half, and ears that ring for four seconds |

- **Only real damage:** a hit refused by a safe zone, a faction or the level shows nothing.
- **No blinking:** a second explosion within four seconds makes no new veil.
- **Under the texts:** the titles, the hearts and the hotbar stay in front, and nothing shows in third person.

The damage of each effect is in `screen.yml`. The images and the sound are in the [resource pack](../resource-pack/README.md): a player
who did not load it sees and hears nothing. See [ADR 0005](docs/adr/0005-screen-effects-in-unused-slots.md).

## Vitals

- **Low health:** under 7 points of health, a player hears their heart every second, louder with less health, and the edge of their
  screen reddens. During an infection, the edge is the one of the infection: half red at first, completely at the end.
- **Health of the others:** a right click on a player shows their health above the hotbar.

The red edge is the one that the game shows near the border of the world. `RedScreen` tells the game of the player that the border is
near, with ProtocolLib. The real border never moves.

## Broken legs

A fall hurts 25 % more than in the vanilla game, and half of that on leaves or on wheat. Each point of damage gives 10 % of
chances to break a leg, so ten points always break it. The armor lowers the damage, not this chance. A fall in a nest stays the
vanilla one and breaks nothing.

A broken leg slows the player a lot, shakes their screen every second and shows the "Broken leg" effect. It stays until a
morphine syringe or a death. It is saved with the world, in `survival_players`.

A right click with the morphine heals oneself, or the friend that is aimed at. A healer with a broken leg comes first, unless they
sneak. The morphine is kept when there is nothing to heal.

Every value is in `injuries.yml`. The module does not know the nests: the plugin tells it who is in one.

## Stealth

The stealth goes from 0 to 100 and is shown on the right of the screen. The higher it is, the closer a monster must be to notice
the player by their noise: 51 blocks when they sprint, 7 when they walk, 1 when they sneak, never when they do nothing.

A monster also sees the player, whatever their stealth and their camouflage, when no block is between them:

| Where the player is | Standing | Sneaking |
|---|---|---|
| In front of the monster, in a field of view of 120 degrees | 16 blocks | 8 blocks |
| Anywhere around it | 6 blocks | 3 blocks |

| Situation | Effect on the stealth |
|---|---|
| Moving | −30, or −10 when sneaking |
| Sprinting, swimming or climbing | −50 more |
| Not on the ground, also in water | −20 |
| Eating or drinking | −15 for 1.5 seconds |
| Holding a lamp that is on | −20 |
| Camouflage in season | Helmet +10, chestplate +20, leggings +15, boots +5. Half of it when a piece is missing or out of season |
| Prismarine crystals in the inventory | The stealth is 0, whatever the player does and wears |

- **Monsters:** the hostile creatures of vanilla, the iron golems and the wild wolves. A creature of MythicMobs follows the vanilla
  creature that it is made from. A monster always answers the player who hits it.
- **Seasons:** the ghillie suit hides in spring, summer and autumn, and the snow one in winter. Out of season, a suit hides nothing.
  The staff chooses the season with `/season`, and `stealth.yml` holds the seasons of each suit. The season is saved with the main
  world, and is summer at first.
- **Shots:** a firearm brings the monsters from 100 blocks. With a silencer, with the AS VAL and with the crossbow, from 20. For
  10 seconds, every monster notices the shooter, whatever they do. A monster that hunts a closer player keeps its prey.

| Command | Permission | What it does |
|---|---|---|
| `/season` | `fireland.season.set` | Shows the season |
| `/season <spring, summer, autumn or winter>` | `fireland.season.set` | Changes it |

Every value is in `stealth.yml`. The score is calculated when it is needed, never saved.

## States of the body

The thirst, the infection, the broken leg and the vaccine are shown as effects of the player, with their own name and icon from the
[resource pack](../resource-pack/README.md).

| State | Vanilla effect used | What the module stops |
|---|---|---|
| Thirst | Unluck | |
| Infection | Infested | Its silverfish |
| Broken leg | Oozing | Its slimes |
| Vaccinated, with the time left | Luck | |

The immunity of a vaccine goes on while the player is away and after a death. The time shown is corrected every five seconds.

## Use it from another module

```java
boolean isThirsty = survival.isThirsty(player.getUniqueId());
boolean isInCombat = survival.isInCombat(player.getUniqueId());
boolean isInfected = survival.infections().isInfected(player.getUniqueId());
boolean isLegBroken = survival.injuries().isLegBroken(player.getUniqueId());
Stealth stealth = survival.stealthOf(player);
```

`PlayerInfectedEvent` and `PlayerCuredEvent` tell who catches an infection and who is healed. A death publishes neither.
`LegBrokenEvent` tells who breaks a leg. `CombatStartedEvent` tells who enters combat.
