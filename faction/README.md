# faction

The factions: members, roles, treasury, levels, perks, the zones they capture and the bounties. The bunkers will come next. This
module uses `progression`, `economy`, `common` and `core`.

- Design: [RFC 0001, the faction module](docs/rfc/0001-faction-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions:
  - [ADR 0001, the factions are saved with the world](docs/adr/0001-factions-are-saved-with-the-world.md)
  - [ADR 0002, the bunkers share one world](docs/adr/0002-bunkers-share-one-world.md)

The code of the bunkers is still in `src`, in the package `faction.bunker`. `FactionLink` connects it to this module, with temporary
tables named `old_...`. It goes away with them.

## Use it

Call the services on the main thread. A `Faction` never changes: ask again to see what is new.

```java
Optional<Faction> faction = module.factions().factionOf(playerId);
Set<UUID> members = module.factions().membersOf(playerId);
boolean isProtected = module.factions().areAllies(victimId, attackerId);
```

| Service | What it does |
|---|---|
| `Factions` | Finds the factions. They are all in memory |
| `Treasury.give(factionId, amount)` | Adds what fits in the treasury, for the gains of the zones |
| `Treasury.spend(leader, price)` | Pays with the treasury, for the bunker |
| `Factions.wereTogether(first, second, date)` | Tells whether two players share a faction, or shared one after a date |
| `FactionMenu.addButton(slot, button)` | Adds the button of another part to the menu |
| `Bounties.amountOn(playerId)` | The money offered for a player, for the sidebar |
| `BountyMenu.open(player, back)` | The menu of the bounties, for the hub |

The zones are in the package `faction.zone`. The bounties are in `faction.bounty`. The plugin only creates `ZoneModule` and
`BountyModule`, after the factions.

Every action answers with a `Refusal`, or with nothing when it is done. The caller shows the refusal.

A faction, its zones and the bounties are saved with the event `PlayerDataSaveEvent`, at the same moment as the inventory and the money of its members.

### Add a perk

1. Add a value to `Perk`, with its price and its level in `factions.yml`.
2. Add its texts under `faction.perk` in both languages, and its icon in `UpgradesMenu`.
3. Check `faction.owns(...)` where it applies.

### Show something new on a zone

`ZoneTask` calculates each zone once a second, then gives its `ZoneState` to every `ZoneView`: the bar at the top of the screen, the
texts, the sounds and the blocks around the mast. Add a class that implements `ZoneView`, and give it to the task in `ZoneModule`.

### Add a value to the zones

Add it to `ZoneValue` with its minimum, and to `new-zone` and each zone of `zones.yml`. The command and the file find it alone.

### Events

`ZoneCapturedEvent`, `BountyPaidEvent`, `FactionCreatedEvent`, `FactionDisbandedEvent`, `FactionChangedEvent`, `MemberJoinedEvent`, `MemberLeftEvent` and `PerkBoughtEvent`.

## Commands

`/faction` is also `/f` and `/fac`. Everything needs `fireland.faction.use`, given to everyone, except the last lines.

| Command | Who |
|---|---|
| `/faction` | A member, opens the menu |
| `/faction info <faction>` and `/faction list [page]` | Everyone |
| `/faction create <name>` and `/faction join <faction>` | A player without faction |
| `/faction deposit <amount>` and `/faction leave` | A member |
| `/faction invite <player>` and `/faction kick <player>` | A moderator |
| `/faction promote, demote <player>` | The leader. Promoting a moderator gives them the faction |
| `/faction withdraw <amount>`, `upgrade`, `perk <perk>`, `rename <name>` and `disband` | The leader |
| The color, in the menu | A leader with `fireland.faction.color` |
| `/faction admin add <player> <faction>`, `kick, promote <player>` and `disband <faction>` | `fireland.faction.manage` |
| `/zone create <zone> <radius>` and `/zone delete <zone>` | `fireland.zone.manage`. The zone is created where the player stands |
| `/zone set <zone> <value> <number>` and `/zone set <zone> teleport` | `fireland.zone.manage` |

## Configuration

`factions.yml` has the price of a creation, the level a player needs, the duration of an invitation and of a bounty, the limits of each level, and the
price of each perk. A mistake stops the start of the server, and the log names the wrong value.

`zones.yml` has the hours of the captures, the values of a new zone and every zone. The commands write in it and keep its comments, and
a change made by hand needs a restart.

## Tests

They need Docker, because they use a real MariaDB.
