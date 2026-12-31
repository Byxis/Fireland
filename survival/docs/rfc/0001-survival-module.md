# RFC 0001: the survival module

- Status: accepted
- Date: 2026-12-13

## Goal

Bring together the systems that act on the body of a player, and make them follow the rules decided in the features document.
Their values move to configuration files.

Left out, for a later version: the icons above the hotbar, and a syringe that fails when the infection is too advanced.

This module needs the [item catalog](../../../items/README.md) to recognize a remedy or a mask.

## Design

### Parts

Each part is a package with its own rules and its own listener. They do not call each other, except through the line below.

| Part | Content |
|---|---|
| `infection` | The six infections, the contagion, the remedies, the spores and the masks |
| `thirst` | The gauge, the drinks, the purification |
| `injury` | The falls, the broken leg, the morphine |
| `stealth` | The discretion score, the camouflage, the noise of the shots |
| `combat` | The thirty seconds of combat, the rule of level 10, the protections of the armor |
| `equipment` | Backpacks, lamp, parachute, compass |

- `thirst` asks `infection` to infect the player, when the water is dirty.

`stealth` listens to the shots of WeaponMechanics itself, because `combat` only needs the hits.

### A part, from the rule to the game

```mermaid
flowchart LR
    paper["Paper, MythicMobs,<br/>WeaponMechanics"] -- an event --> listener["Listener<br/>reads the game"]
    listener --> rules["Rules<br/>calculate, know nothing of Paper"]
    rules --> listener
    listener -- effects, damage, text --> player["The player"]
    listener -- publishes --> event(["PlayerInfectedEvent"])
    session[("Session of the player")] --- rules
```

The rules receive the dice and the clock from outside. A test can therefore check "33 % of chances" or "after five minutes"
without waiting and without luck. See [ADR 0001](../adr/0001-rules-apart-from-the-game.md).

### What the player sees

A state of the body is shown as an effect of the player, with a name and an icon from the resource pack, see
[ADR 0002](../adr/0002-states-shown-as-vanilla-effects.md).

At 30 of thirst or less, the player cannot sprint and the health no longer comes back, as with the hunger.

### Time

Every end is stored as a date, never as a number of ticks left. An infection continues while the player is away. When they come
back, at least one minute remains, once for each infection.

One task per second runs all the parts for the connected players. Today, each part has its own.

### Protection against the infection

The chance is 33 % for every infection, reduced by the armor. A full set gives:

| Leather | Gold | Chainmail | Copper | Iron | Diamond | Netherite |
|---|---|---|---|---|---|---|
| 10 % | 15 % | 25 % | 30 % | 40 % | 60 % | 80 % |

A helmet counts for 20 % of this number, a chestplate for 40 %, leggings for 25 % and boots for 15 %. With a netherite set, the
chance is therefore 33 % × 20 %, about 7 %.

### Configuration files

`infections.yml` (duration, damage, effects, sources, zombie at death), `thirst.yml`, `injuries.yml`, `stealth.yml`,
`combat.yml`, `armor.yml`, `equipment.yml` and `backpacks.yml`.

### Tables

| Table | Content |
|---|---|
| `survival_players` | Infection, its end, immunity, thirst, broken leg, next purification |
| `survival_backpacks` | The content of each backpack, by its own number |

### Can two players fight?

One rule, in `combat`, answers for the whole game: no fight with a protected player, between allies, or before level 10. It needs
answers from modules that this one does not know. It asks a small interface, `CombatPermission`, and the `plugin` module answers
with the levels (`progression`), the alliance (`faction`), and the protection (`world` and `nest`).

### Events

`PlayerInfectedEvent`, `PlayerCuredEvent`, `LegBrokenEvent` and `CombatStartedEvent`.

### Commands

| Command | Who | What it does |
|---|---|---|
| `/infection give <player> <kind>` | Administrators | Infects |
| `/infection cure <player>` | Administrators | Heals |
| `/thirst <player> <amount>` | Administrators | Changes the gauge |
| `/season <season>` | Administrators | Changes the season, which tells what camouflage hides |
| `/backpack <player>` | Staff | Shows the backpacks of a player |

The secret code sent by the weapons disappears: the module listens to the shots of WeaponMechanics.

### Decided with the code of the infection

Choices that this document left open. Each one is easy to change.

- **Order of the infections:** a vaccine goes from the mildest to the worst: primary, bubonic, keratinic, necrophagic, mycelial, brutal. It
  does nothing to the brutal one, and is kept.
- **Dirty water:** the armor does not protect from a drink.
- **Gas mask:** the spores wear it out as the poison does, 0.2 % every second, so a new one lasts 500 seconds. It
  does not stop the effects of an infection.
- **Withering:** a death by Wither counts as a death by infection for an infected player.
- **Useless remedy:** it is kept, and a message says why.

### Decided with the code of the broken legs

Choices that this document left open. Each one is easy to change.

- **Pain:** the screen shakes every second instead of every two seconds, without the tiny damage of the old code. The hits received
  just after that damage did not push the player back. The slowness no longer stops between two shakes.
- **Deadly fall:** it does not break the leg, so the player does not read about a leg before they die.
- **Injured healer:** the same rule as for the infection. They come first, unless they sneak.
- **Useless morphine:** it is kept, and a message says why.
- **Statistics:** each broken leg is recorded with its place.

### Decided after the first tests of the stealth

A player who stood still was never noticed, even in front of a monster.

- **Sight:** a monster notices a player in its field of view, and any player very close to it, when no block is between them. The
  stealth and the camouflage change nothing to it. Decided: 16 blocks in a field of view of 120 degrees, 8 when the player sneaks.
- **All around:** 6 blocks, 3 when the player sneaks.
- **Noise:** the distance calculated from the stealth, and the shots, work as before, also behind a wall.
- **Revealing item:** prismarine crystals anywhere in the inventory bring the stealth down to 0, whatever the armor. The sight of
  the monsters and the shots do not change.

## Edge cases

| Case | What happens |
|---|---|
| A player leaves while infected, and the time runs out | One minute remains when they come back |
| They leave and come back again and again | The minute is given once for each infection |
| A player hits an infected player with bare hands | 33 % in both directions, reduced by the armor |
| The vaccine on an infected player | The infection becomes the next one, and its time starts again |
| A vaccinated player leaves or dies | The immunity goes on, and the state shows what is left when they come back |
| The berserker serum on an infected player | They die, and nothing else happens |
| The normal syringe on a friend with the Mycélienne | Refused, the same rule as on oneself |
| An infected healer | Allowed to heal a friend, see the open questions |
| An infected player dies from a fall | The message says the fall |
| A fall on wheat | Half of the damage, where the farmland is protected. Elsewhere, the fall destroys the wheat first |
| A fall in a nest | The vanilla damage, and no broken leg |
| A player leaves with a broken leg | It is still broken when they come back |
| A fourth firearm in the hotbar or in the left hand | It goes to the rest of the inventory, or takes the place of another item when it is full |
| The inventory only holds firearms | The fourth one stays in the hotbar: nothing is dropped |
| A click with an item in each hand | Counts once, for the main hand |
| A mask put on with a full inventory, or from the left hand | The two items are exchanged |
| An empty bottle with a full inventory | It falls on the ground |
| The server restarts | The purification delay, the infection and the thirst are kept |
| A partial camouflage | Each piece gives half of its value. The full set gives everything |
| A camouflage out of season | It hides nothing. The staff chooses the season, and the file holds the seasons of each suit |
| A shot from far away | Both players are in combat, also with an explosion |
| A hit from a zombie | No combat |
| A player stands still in front of a monster | It notices them, from the distance of its sight |
| A monster behind a wall | It only notices the player by their noise |
| Kicked or restarted during a combat | Decided: the player does not die, whatever the reason of the kick |
| Kicked during a combat, then back before its end | The combat goes on. A second connection with the same account is a kick, so it is not a way out |
| An explosion that also hurts who caused it | They are hurt, and it does not count as a fight |
| An administrator in creative mode hits a player | Only the player is in combat |
| Connection lost during a combat | The player dies, as today |
| They leave more than five seconds after the last hit | Decided: the last attacker is still their killer for the whole combat. If they are connected, they get the pocket money, the experience and the bounty |
| A backpack changes hand while it is open | The content follows the number of the backpack |
| Two backpacks with the same number, for example after a copy in creative mode | The second one gets a new number and is empty |
| A player carries two backpacks, or two belts | None of the two opens, and a message says why |
| A player carries a belt and a backpack | Both open |
| A filled backpack goes in a chest | Refused, except in a chest of a bunker |
| `backpacks.yml` gives fewer places than before | The items already inside keep their places |
| A belt that already holds something else than ammunition | It can be taken out, but not put back |
| A filled backpack is destroyed, for example in lava | Its content is lost with it |
| The staff looks at a backpack that is in use | They see it live and cannot take anything |
| The database does not answer | The backpack does not open, and nothing already in memory is lost before the server stops |
| The lamp is not in the hand | It does not use its battery |
| The parachute | One click opens it until the ground, and it breaks after 20 times, when it lands for the last time |
| A parachute lost during its last fall | It breaks at the next click, without opening |
| A battery on a full lamp | The battery is kept |

## Tests

Written before the code:

- **Infection:** each chance at its exact limit with chosen dice, each remedy on each infection, and the minute of the return.
- **Thirst:** each way of moving, and the limits at 30 and at 0.
- **Injuries:** the chance at its exact limit, the soft landings, the nest, and who the morphine heals.
- **Stealth:** each line of the score, alone and together, the partial camouflage, and each distance of the sight.
- **Combat:** each reason for leaving, each kind of damage, and two members of the same faction.
- **Backpacks:** on a real MariaDB, with an open bag that changes hand.

What only a real player can show: the sounds, the feeling of the parachute, and the zombies that come to a shot.

## Open questions

1. **The table of the protections.** Proposed: the one above. Netherite keeps its 80 %, and the other materials grow in order.
2. **An infected player who wants to heal a friend.** Decided: yes, but their own health comes first. Proposed: a right click heals the
   healer, and a right click while sneaking heals the friend.
