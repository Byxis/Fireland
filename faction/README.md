# faction

The factions: members, roles, treasury, levels and perks, their bunkers, the zones they capture and the bounties. This module uses
`progression`, `economy`, `items`, `common` and `core`.

- Design: [RFC 0001, the faction module](docs/rfc/0001-faction-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions:
  - [ADR 0001, the factions are saved with the world](docs/adr/0001-factions-are-saved-with-the-world.md)
  - [ADR 0002, the bunkers share one world](docs/adr/0002-bunkers-share-one-world.md)

## Use it

Call the services on the main thread. A `Faction` never changes: ask again to see what is new.

```java
Optional<Faction> faction = module.factions().factionOf(playerId);
Set<UUID> members = module.factions().membersOf(playerId);
boolean areAllies = module.factions().areAllies(victimId, attackerId);
```

| Service | What it does |
|---|---|
| `Factions` | Finds the factions. They are all in memory |
| `Treasury.give(factionId, amount)` | Adds what fits in the treasury, for the gains of the zones |
| `Treasury.spend(factionId, price)` | Pays with the treasury, for the bunker |
| `Factions.wereTogether(first, second, date)` | Tells whether two players share a faction, or shared one after a date |
| `FactionMenu.addButton(slot, button)` | Adds the button of another part to the menu |
| `Bounties.amountOn(playerId)` | The money offered for a player, for the sidebar |
| `BountyMenu.open(player, target, back)` | Offers money for a player, for the profile of the hub |
| `Bounties.refuse(player, target)` and `Bounties.endOn(playerId)` | Whether a bounty can be offered, and when it ends, for the profile |

The zones are in the package `faction.zone`. The bounties are in `faction.bounty`. The plugin only creates `ZoneModule` and
`BountyModule`, after the factions.

A player is told that they come close to a zone, or go away from it, at most once a minute for each zone.

Every action answers with a `Refusal`, or with nothing when it is done. The caller shows the refusal.

The factions, their zones and the bounties are saved with the event `PlayerDataSaveEvent`, at the same moment as the inventory and the
money of the members.

### Add a perk

1. Add a value to `Perk`, with its price and its level in `factions.yml`.
2. Add its texts under `faction.perk` in both languages, and its icon in `UpgradesMenu`.
3. Check `faction.owns(...)` where it applies.

### Show something new on a zone

`ZoneTask` calculates each zone once a second, then gives its `ZoneState` to every `ZoneView`: the bar at the top of the screen, the
texts, the sounds and the blocks around the mast. Add a class that implements `ZoneView`, and give it to the task in `ZoneModule`.

### Add a value to the zones

Add it to `ZoneValue` with its minimum, and to `new-zone` and each zone of `zones.yml`. The command and the file find it alone.

### Bunkers

`BunkerModule` is started after `FactionModule`. The factions do not know the bunkers: the module adds its own button to their menu.

- A chest is a `BunkerChest`, one inventory for the whole faction. `BunkerChest.isOpenIn(view)` tells whether a player looks at one, for
  the rule of the backpacks.
- The plugin gives a `BunkerAccess`, which tells whether a player is in a safe zone or in a fight.
- `Stock` counts what a machine made, from a date, without any task.

The wool, the carpets and the banners that are light gray or red in a schematic take the color of the faction. A new color
is pasted at the next visit.

To add a look, add it under `skins` in `bunkers.yml`, and put one schematic for each level in `plugins/Fireland/bunker`. To add a product,
add it under `production`, with an identifier of `items.yml`.

### Events

`FactionCreatedEvent`, `FactionDisbandedEvent`, `FactionChangedEvent`, `MemberJoinedEvent`, `MemberLeftEvent`, `PerkBoughtEvent`,
`BunkerUpgradedEvent`, `ZoneCapturedEvent` and `BountyPaidEvent`.

## Commands

`/faction` is also `/f` and `/fac`. Everything needs `fireland.faction.use`, given to everyone, except the last lines.

| Command | Who |
|---|---|
| `/faction` | A member, opens the menu |
| `/faction info <faction>` and `/faction list [page]` | Everyone |
| `/faction create <name>` and `/faction join <faction>` | A player without faction |
| `/faction deposit <amount>` and `/faction leave` | A member |
| `/faction chat <message>`, or `!<message>` in the chat | A member of a faction that owns the faction chat. The console reads it too |
| `/faction invite <player>` and `/faction kick <player>` | A moderator |
| `/faction promote, demote <player>` | The leader. Promoting a moderator gives them the faction |
| `/faction withdraw <amount>`, `upgrade`, `perk <perk>`, `rename <name>` and `disband` | The leader |
| The color, in the menu | A leader with `fireland.faction.color` |
| `/faction admin add <player> <faction>`, `kick, promote, demote <player>`, `deposit, withdraw <amount> <faction>`, `level set, add <level> <faction>` and `disband <faction>` | `fireland.faction.manage` |
| `/zone create <zone> <radius>` and `/zone delete <zone>` | `fireland.zone.manage`. The zone is created where the player stands |
| `/zone set <zone> <value> <number>` and `/zone set <zone> teleport` | `fireland.zone.manage` |

`/bunker` needs `fireland.faction.use` too.

| Command | Who |
|---|---|
| `/bunker` | A member, enters the bunker of the faction |
| `/bunker join <faction>` | An invited visitor, or `fireland.bunker.manage` |
| `/bunker info [faction]`, `level set, add <level> <faction>` and `invite <player> <faction>` | `fireland.bunker.manage` |

`fireland.bunker.manage` also gives the chests and the machines of every bunker.

## Configuration

`factions.yml` has the price of a creation, the level a player needs, the duration of an invitation and of a bounty, the limits of each
level, and the price of each perk. `bunkers.yml` has the levels, the production and the looks of the bunkers. A mistake stops the start
of the server, and the log names the wrong value.

`zones.yml` has the hours of the captures, the values of a new zone and every zone. The commands write in it and keep its comments, and
a change made by hand needs a restart.

## Tests

They need Docker, because they use a real MariaDB.
