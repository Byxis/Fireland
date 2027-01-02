# RFC 0001: the faction module

- Status: accepted
- Date: 2026-12-23

## Goal

One module holds what players own and defend together: factions, bunkers, capture zones and bounties. The rules are the ones
decided in the features document. This RFC explains them in full, lists the bugs of version 5, and says how the module is built.

The last choices of Alexis are in [Decisions of the review](#decisions-of-the-review).

### Borders

| Subject | Module | What this module does |
|---|---|---|
| Capture zones and bounties | `faction` | Everything, as in the approved list of modules |
| Safe zones, heliport, respawn | `world` | Only asks whether a player is in a safe zone |
| Essaims: groups, expeditions and their rewards | `nest` | Gives the faction of a player and its members |
| Fights between players | `survival`, assembled by `plugin` | Only answers whether two players are allies |
| Compass that shows a position to the faction | `survival` | Gives the members, `plugin` makes the link |
| Hub menu | `plugin` | Gives the menus of the factions and of the bounties |

Left out: diplomacy between factions, a trophy room, and more than one bunker for each faction.

## Factions

### Life of a faction

- Creating a faction costs 1,000 $ and needs level 10. Joining one needs level 10 too.
- A player has one faction at most.
- The name has at most 16 characters: letters, accents, digits, `-`, `_` and `.`. Two names that differ only by capitals or
  accents are the same name.
- An invitation lasts 20 minutes. It is for one player and one faction. A restart cancels it.
- The creation and the end of a faction are announced to the whole server.

### Roles

| Action | Member | Moderator | Leader |
|---|---|---|---|
| Deposit money, use the bunker, take its production | Yes | Yes | Yes |
| Teleport to an owned zone | Yes | Yes | Yes |
| Invite into the faction, invite a visitor into the bunker | | Yes | Yes |
| Kick | | Members only | Everyone else |
| Withdraw money | | | Yes |
| Buy a level or a perk, turn friendly fire on or off | | | Yes |
| Promote, demote, give the leadership | | | Yes |
| Rename, change the color, disband | | | Yes |
| Upgrade the bunker, change its skin | | | Yes |

There is always exactly one leader. The leader cannot leave: they give the leadership or disband. Giving the leadership asks for a
confirmation, and the old leader becomes a moderator.

### Levels

A level costs the whole treasury, that is the maximum of the current level. Level 11 is the last one.

The treasury also pays a new name: half of the maximum of the current level, so 1,000 $ at level 0. It is never free, to avoid spam.

| Level | Members | Maximum money |
|---|---|---|
| 0 | 3 | 2,000 $ |
| 1 | 4 | 3,000 $ |
| 2 | 6 | 5,000 $ |
| 3 | 7 | 8,000 $ |
| 4 | 8 | 12,000 $ |
| 5 | 10 | 15,000 $ |
| 6 | 12 | 20,000 $ |
| 7 | 15 | 28,000 $ |
| 8 | 20 | 38,000 $ |
| 9 | 25 | 50,000 $ |
| 10 | 30 | 100,000 $ |
| 11 | 35 | 200,000 $ |

### Perks

The treasury pays them, once for the life of the faction.

| Perk | Price | Level | What it does |
|---|---|---|---|
| Friendly fire | 5,000 $ | 2 | Members cannot hurt each other. The leader can turn it off and on again |
| Zone capture | 4,000 $ | 2 | The members can capture zones |
| Chat prefix | 2,000 $ | 3 | The name of the faction, in its color, before the name of the player |
| Faction chat | 3,000 $ | 3 | `/faction chat <message>`, or `!<message>` in the chat, writes to the connected members only. The console keeps it |
| Skins | 12,000 $ | 4 | Gives the permission of the faction skins, `csp.skin.Faction`, to every member |
| Names | 6,000 $ | 5 | The members see each other's name above the head at any distance. Everyone else reads a name only within 4 blocks, see the hub |
| Zone teleport | 20,000 $ | 6 | Teleport to an owned zone |

The leader can choose the color if they have the permission `fireland.faction.color`, given today to the Veteran and Strategist
ranks. The color stays if they lose the rank or give the leadership.

### Edge cases

| Case | What happens |
|---|---|
| The invited player already has a faction | Refused when inviting, not only when joining |
| The faction is full | Refused when inviting and again when joining |
| Two invitations from two factions | Both are valid. Joining one cancels the others |
| The faction was renamed after the invitation | The invitation still works, because it knows the number of the faction |
| A moderator kicks a moderator or the leader | Refused |
| A kicked player is not connected | They are kicked, and read it when they come back |
| A member leaves or is kicked while in the bunker | They go back to where they were |
| A new name that is taken, forbidden or the same | Refused before the payment |
| A deposit above the maximum | What fits is deposited, the rest stays in the pocket |
| An amount that is negative, zero or not a number | The command refuses it with a message |
| Two members withdraw or pay at the same moment | One after the other, in memory. The second is refused if the money is gone |
| A perk by command without the level | Refused, with the same check as the menu |
| The leader never comes back | The staff names a new leader |
| A faction is disbanded | Its members, its invitations and its zones are free, and its bunker is erased. Its money and the items of the bunker are lost, and the confirmation lists them |
| `/faction info` on an unknown name | A clear message |

## Bunkers

A faction of level 5 has a bunker. It is created for free at the first visit of a member, at level 1. The leader upgrades it up to
level 13.

### Coming and going

- A member enters from a safe zone, with `/bunker` or the menu.
- The leader and the moderators invite visitors, connected players only. A visitor enters from a safe zone with
  `/bunker join <faction>` or a click on the message.
- An invitation is valid as long as the person who sent it is inside. When they leave, their visitors leave too.
- Leaving brings the player back to where they were before.

### Upgrades

The money comes from the treasury and the tokens from the leader. The price in money is the maximum of the faction level that is
required.

| Upgrade | Money | Tokens | Faction level | What it brings |
|---|---|---|---|---|
| 1 to 2 | 15,000 $ | | 5 | Steaks |
| 2 to 3 | 15,000 $ | | 5 | Twice the steaks, second chest |
| 3 to 4 | 20,000 $ | | 6 | Third chest |
| 4 to 5 | 28,000 $ | | 7 | Fourth chest, scrap, powder, repair kits |
| 5 to 6 | 28,000 $ | | 7 | Twice the scrap and the powder, three times the repair kits |
| 6 to 7 | 38,000 $ | | 8 | Medicine, painkillers, serum |
| 7 to 8 | 38,000 $ | 250 | 8 | Fifth and sixth chests |
| 8 to 9 | 38,000 $ | 275 | 8 | Seventh and eighth chests |
| 9 to 10 | 38,000 $ | 300 | 8 | Ninth and tenth chests |
| 10 to 11 | 38,000 $ | 325 | 8 | A new look |
| 11 to 12 | 38,000 $ | 350 | 8 | A new look |
| 12 to 13 | 38,000 $ | 375 | 8 | A new look |

```mermaid
flowchart TD
    click["The leader confirms"] --> check{"Faction level, treasury,<br/>last level not reached?"}
    check -- no --> refuse["Refused, with the reason"]
    check -- yes --> close["The bunker is closed"]
    close --> tokens{"Tokens paid by the leader?"}
    tokens -- no --> refuse
    tokens -- yes --> money{"Money still in the treasury?"}
    money -- no --> refund["The tokens are given back"]
    refund --> refuse
    money -- yes --> level["The money is taken and the new level counts,<br/>at the same moment"]
    level --> warn["Everyone inside is warned:<br/>10 seconds"]
    warn --> out["Everyone goes back,<br/>and the bunker is built,<br/>without stopping the server"]
```

### Chests

Each chest has 54 slots, instead of 27. A chest is one single inventory in memory, whoever opens it, so two members see each other's
moves. Its slots only contain items, never a button. Members and staff can open it, visitors cannot.

The backpacks are allowed in these chests. `survival` holds this rule, and `plugin` tells it which inventories are chests of a
bunker.

### Production

| Item | From level | Quantity |
|---|---|---|
| Steaks | 2, then 3 | 32, then 64 a day |
| Scrap | 5, then 6 | 32, then 64 a day |
| Powder | 5, then 6 | 10, then 20 a day |
| Repair kits | 5, then 6 | 1, then 3 a week |
| Medicine | 7 | 48 a day |
| Painkillers | 7 | 18 a day |
| Berserker serum | 7 | 1 a week |

A machine never holds more than the quantity of its row, and it also works while the server is off. Any member can empty it, for the
whole faction, and so can the staff.

### Skins

There are 11 skins: default, tropical, aquatic, luxurious, catacombs, mycelial, magmatic, military, futuristic, cave and icy. The
leader needs the permission of the skin, `fireland.bunker.skin.<skin>`. These permissions keep their French names, because some
were bought and are kept by the reset. A skin can be changed once a day.
The delay is `skin-days` in `bunkers.yml`.

### Color

The wool, the carpets and the banners that are light gray or red in a schematic take the color of the faction. A new color
is pasted at the next visit of the bunker.

### Edge cases

| Case | What happens |
|---|---|
| The treasury does not have the money, or the leader the tokens | Refused, and nothing is taken |
| The leader leaves between the payment and the upgrade | The upgrade is done, because it belongs to the faction |
| The faction is disbanded between the payment and the upgrade | The tokens are given back |
| The treasury is spent on something else while the leader pays the tokens | The tokens are given back |
| Two clicks on the upgrade | The bunker is already closed, so the second click is refused |
| Level 13 | The button says that it is the last level |
| Someone enters during the 10 seconds | Refused, with the reason |
| The menu of the faction is opened outside a safe zone | The bunker button is refused, as the command |
| A visitor clicks on a machine | Refused, unless they are staff |
| The inventory is full when taking the production | What fits is given, the rest stays in the machine |
| Two members empty the same machine | The second one gets what is left |
| An upgrade doubles a production | What was already produced does not change. Only the next hours count double |
| `/bunker join` with several invitations | The player enters the bunker they named |
| The visitor comes back while the person who invited them is inside | Allowed |
| The person who invited loses the connection | Their visitors go back |
| A player disconnects inside | They come back to where they were before entering |
| The server crashes with players inside | The same: the place is saved, and checked when they join |
| The place to go back to no longer exists | The spawn of the main world |
| A skin has no schematic for this level | Refused, and the delay does not start. The menu shows it as unavailable |
| A schematic is missing when the bunker is upgraded | The default skin is used, and the log names the file |
| The bunker is not built yet, or the server just started | The player is told to wait, and enters when it is ready if they still can |
| Another member comes during the build or an upgrade | The same: they wait, and enter when it is ready |
| The server crashes during the build | The next visit builds it again from the start |
| The leadership changes | The skin stays, even if the new leader does not own it |
| More than 45 connected players | The list of invitations has pages |

## Capture zones

### Owning a zone

- The capture is open from 18:00 to 20:00, Paris time.
- A player counts if they are alive, in survival or adventure mode, level 10, and in a faction with the capture perk.
- A captured zone is protected for one hour. Then it can be taken again, if the capture is still open.
- A zone gives 500 $ a day to the treasury. After 7 days, it becomes free, and gives 2,000 $ to the treasury and 20 tokens to each
  participant.
- The members present at the capture receive 300 points of experience.

These values are the ones of the first zones. Each zone has its own in `zones.yml`.

### How the points move

A zone keeps the points of one faction at a time, from 0 to 100. A capture alone takes 5 minutes, whatever the number of players.

| Who is in the circle | What happens |
|---|---|
| One faction has more players than each other one, and the points are its own | Its points go up |
| The same, but the points belong to another faction | These points go down twice as fast. At 0, the points of the faction start |
| Two factions share the first place | Nothing moves |
| Nobody, and the zone has no owner | The points go down twice as fast |
| Nobody, and the zone has an owner | Nothing moves |

After the hour of protection, the owner has 90 points. An attacker brings them down to 0, then goes up to 100. The owner keeps the
zone, and its gains, until this moment.

```mermaid
stateDiagram-v2
    [*] --> Free
    Free --> Protected: a faction reaches 100
    Protected --> Owned: one hour
    Owned --> Protected: another faction reaches 100
    Protected --> Free: the faction is disbanded
    Owned --> Free: 7 days, or the faction is disbanded
```

### Participants

At the end of the 7 days, the 20 tokens go to the members who took part in the capture:

- the ones who stood in the circle;
- the ones who stayed less than 50 blocks away for at least half of the capture.

They must still be in the faction. A participant who is not connected receives the tokens too.

### Teleport to a zone

With the perk, a member can go to an owned zone from the menu: 15 seconds without moving, and once an hour. The price of the zone,
500 $, is always asked to the player, on arrival. The teleport is refused in combat or infected, as the heliport.

### Edge cases

| Case | What happens |
|---|---|
| A player is already in the circle at 18:00 | The capture starts alone |
| 20:00 passes during a capture | It goes on while its faction has players in the circle. No other faction can start |
| A player dies, changes world, or becomes a spectator | They no longer count, at once |
| A player changes faction in the circle | They count for the new one |
| The treasury is full | The gain stops at the maximum, and the rest is lost. The members are told |
| Two zones are free at the same time | Both are handled |
| The server is off at midnight | The missed days are paid at the next start |
| The server is off when the 7 days end | The zone becomes free at the next start, with its last gain |
| The faction loses the zone before the 7 days | No last gain and no tokens |
| The faction is renamed | It keeps its zones |
| The faction is disbanded | Its zones are free at once |
| The zone is lost during the 15 seconds | No teleport, nothing is paid |
| The player spends their money during the 15 seconds | No teleport, with the reason |
| The server restarts during a capture | The points go back to 0, or to 90 for an owner |
| A zone is removed from `zones.yml` | Its data is ignored, and the log says it |

## Bounties

- A player puts a bounty on a connected player from their profile, by steps of 10, 100 or 1,000 $.
- Bounties on the same target add up. They last 14 days, and an addition starts the 14 days again.
- The target has the mention "(Recherché)" in the sidebar, and everyone sees the bounty in the
  [survivors](../../../hub/docs/adr/0003-player-profile.md).
- The killer receives the whole amount, and the server is told.

### Edge cases

| Case | What happens |
|---|---|
| The target is a member of the same faction | Refused |
| Both players have no faction | They can target each other |
| The player targets themselves | Refused, except with `fireland.bounty.self`, for the tests |
| The killer is in the faction of the target | No payment, and the bounty stays |
| The killer was in the same faction less than 7 days ago | The same, whoever left: the killer or the target |
| The target dies without a killer | The bounty stays |
| The target is killed by a shot or an explosion of a player | It counts as a kill |
| The target disconnects during a combat | The last attacker is paid during the 30 seconds of the combat, if they are still connected |
| The bounty ends | The money is lost |
| The target does not come back for 14 days | The same |

## Design

### Parts

| Package | Content |
|---|---|
| `faction` | Factions, members, roles, invitations, treasury, levels, perks |
| `faction.bunker` | Visits, upgrades, chests, production, skins |
| `faction.zone` | Schedule, points, gains, participants |
| `faction.bounty` | Bounties and their payment |

The factions do not know the three other parts. Bunkers, zones and bounties use the factions, and never each other.

### Services

| Service | What the other modules call |
|---|---|
| `Factions` | `factionOf`, `membersOf`, `areAllies` |
| `FactionMenu`, `BountyMenu` | `open`, for the hub |
| `Bounties` | `amountOn`, for the sidebar |

Every faction is loaded when the server starts, and stays in memory. There are at most a few hundred, so nothing asks the database
during the game. `areAllies` is true when the two players are in the same faction, and its friendly fire is off.

A refusal is a value of an enum, such as `NOT_ENOUGH_MONEY`, and the caller chooses the text. The codes `#F001` disappear.

### Rules without Paper

`CapturePoints`, `Production`, `Role` and `FactionName` only calculate. They receive the clock from outside, as in
[survival](../../../survival/docs/adr/0001-rules-apart-from-the-game.md). One task per second reads who is in each circle and
gives it to `CapturePoints`. Nothing depends on the entry into a region any more, which caused several bugs.

### Links made by `plugin`

| What this module needs | Who answers |
|---|---|
| Is this player in a safe zone? | `world`, and `src` until it moves |
| Can this player travel, neither in combat nor infected? | `survival`, and `src` until it moves |

Both are a `Predicate<Player>` received when the module starts. The countdown before a teleport is also needed by the heliport and
the essaims, so it goes in `common`.

### A purchase of the faction

```mermaid
sequenceDiagram
    participant Leader
    participant Menu as Menu or command
    participant Factions
    participant Events as Name tags, chat

    Leader->>Menu: buys a perk
    Menu->>Factions: buy(leader, perk)
    Factions->>Factions: role, level, treasury, not owned yet
    alt accepted
        Factions->>Factions: takes the money, adds the perk
        Factions-->>Events: PerkBoughtEvent
        Factions-->>Menu: bought
    else refused
        Factions-->>Menu: the reason
    end
```

### Files

| File | Content |
|---|---|
| `factions.yml` | Price of a creation, levels, perks, duration of an invitation, duration of a bounty |
| `bunkers.yml` | Upgrades, number of chests, production, skins, name of the world |
| `zones.yml` | Schedule, and for each zone: place, circle, gains, durations, place and price of the teleport |

A mistake in a file stops the start, as in
[progression](../../../progression/docs/adr/0001-game-values-in-configuration-files.md). `/zone create` writes in `zones.yml`.

### Tables

| Table | Content |
|---|---|
| `faction_factions` | Number, name, color, level, money, friendly fire, date of creation |
| `faction_members` | Player, faction, role, date |
| `faction_unlocks` | The perks bought |
| `faction_departures` | Who left which faction, and when, for the bounties |
| `faction_bunkers` | Place in the world, level, skin, date of the last skin |
| `faction_bunker_items` | One row for each stored item |
| `faction_bunker_stocks` | For each machine: what it holds, and since when |
| `faction_visits` | Where each visitor goes back |
| `faction_zone_owners` | Zone, faction, date of the capture, last day paid |
| `faction_zone_participants` | The players who will receive the tokens |
| `faction_zone_times` | How long each faction held each zone, shown in the menu |
| `faction_zone_travels` | When each player last teleported to a zone, for the hour between two teleports |
| `faction_bounties` | Target, amount, date of the last addition |

A faction is known by its number, so a new name changes one row. Nothing is copied from version 5, because the reset erases the
factions. The names of the tables of version 5, such as `faction_perks`, are not used again: `CREATE TABLE IF NOT EXISTS` would
keep the old table without any error.

Everything is saved with the world, see [ADR 0001](../adr/0001-factions-are-saved-with-the-world.md). The bunkers stay in one world,
see [ADR 0002](../adr/0002-bunkers-share-one-world.md).

### Events

| Event | Who listens |
|---|---|
| `FactionCreatedEvent`, `FactionDisbandedEvent` | Announcement, bunkers, zones, statistics |
| `FactionChangedEvent`: name, color or friendly fire | Chat prefix, name tags |
| `MemberJoinedEvent`, `MemberLeftEvent` with the reason | Chat prefix, name tags, bunkers, bounties |
| `PerkBoughtEvent` | Chat prefix, name tags |
| `BunkerUpgradedEvent`, `ZoneCapturedEvent`, `BountyPaidEvent` | Announcement, statistics |

### Commands

| Command | Who | What it does |
|---|---|---|
| `/faction`, `/f`, `/fac` | Everyone | Shows their faction |
| `/faction info <faction>` and `/faction list [page]` | Everyone | One faction, or all of them by level |
| `/faction create, invite, join, leave, kick, promote, demote, rename, disband` | By role | The life of the faction |
| `/faction deposit <amount>` and `/faction withdraw <amount>` | By role | The treasury |
| `/faction upgrade` and `/faction perk <perk>` | Leader | Buys a level or a perk |
| `/faction admin add, kick, promote or disband ...` | Staff | Helps a faction without its leader |
| `/faction admin deposit, withdraw <amount> <faction>` and `/faction admin level set, add <level> <faction>` | Staff | Changes the money or the level of a faction. Nobody pays |
| `/bunker` | Members | Enters their bunker |
| `/bunker join <faction>` | Visitors, staff | Enters the named bunker. The staff needs no invitation |
| `/bunker info [faction]` | Staff | Level, place and players of a bunker |
| `/bunker level set, add <level> <faction>` | Staff | Changes the level of a bunker. Nobody pays, and the level of the faction does not matter |
| `/bunker invite <player> <faction>` | Staff | Invites a visitor for one visit, even if no member is inside |
| `/zone create <zone> <radius>` and `/zone delete <zone>` | Staff | A new zone where the staff member stands |
| `/zone set <zone> <value> <number>` and `/zone set <zone> teleport` | Staff | Changes a gain or a duration, or the arrival place |

Disbanding, giving the leadership and upgrading the bunker ask for a confirmation in a Dialog, instead of a second command with
`yes`.

### Permissions

| Before | Now |
|---|---|
| `fireland.command.faction.create`, `.join`, `.invite`... | `fireland.faction.use`, given to everyone |
| `fireland.command.faction.color` | `fireland.faction.color` |
| `fireland.admin.faction` | `fireland.faction.manage` |
| `fireland.bunker.mod` | `fireland.bunker.manage` |
| `fireland.bunker.skin.<skin>` | The same |
| None | `fireland.zone.manage` |
| The name written in the code | `fireland.bounty.self` |

### On the server

The pull requests of the code will add these steps to [Upgrade to version 6](../../../docs/upgrade.md):

- the permissions above;
- `zone-capture.yml` becomes `zones.yml`. The real time of a capture was the value of the file divided by 1.5, and it will be the
  value of the file;
- the zones are placed again on the new map;
- the steak and the medicine of the machines are added to `items.yml`, which does not have them.

## Bugs of version 5

Found by reading the code. None was reproduced in the game. **New** marks the ones that were not in the features document.

### Factions

| Bug | Cause |
|---|---|
| Nobody can accept an invitation | Written in the table `invite`, read in `faction_invite` |
| Disbanding stops in the middle, and the bunker stays | The last query names a table that is not in it |
| Disbanding removes the prefix of every connected player, and takes them out of every bunker | The leaving event is sent for all of them |
| The announcement says "La faction yes" | The wrong word of the command is used |
| A moderator can kick the leader | The message of refusal is sent, then the kick goes on |
| The new leader cannot disband | Only the role changes, not the leader written in the faction |
| Renaming takes the money and fails | The payment comes first, and one query uses the missing table `invite` |
| **New:** a renamed faction loses its zones at the next save | The zones in memory keep the old name |
| **New:** a disbanded faction still owns its zones in memory | Nothing tells the zones |
| **New:** the name `server` hides the names of all its members | The team of the players without faction has the same name |
| **New:** a prefix or a skin that was just bought does nothing until the next connection | Only friendly fire listens to the purchase |
| **New:** a new color does not change the names above the heads | The team keeps its first color until a restart |
| Friendly fire off does not stop the shots | Only the direct hits are checked |
| The command sells a perk below its level | Only the menu checks it |
| An amount that is not a number breaks the command | It is not checked |
| **New:** an unknown name blocks the server, then breaks the command | The name is asked to Mojang on the main thread |
| On an empty database, no table of the factions exists | The method that creates them is never called |

### Bunkers

| Bug | Cause |
|---|---|
| The content of the chests is probably lost at a restart | The column is `owner` in the table and `faction` in the queries |
| **New:** a new skin is lost at a restart, and the next upgrade pastes the old one | Only the date of the change is saved |
| **New:** the default skin never replaces a missing one | The code looks for `default 5.schem`, with a space, instead of `default5.schem` |
| **New:** a member can enter the bunker from the middle of the map | The menu does not check the safe zone, and the flag of a captured zone opens this menu |
| **New:** the save stops with an error when one of several loaded bunkers is empty | The list is changed while it is read |
| **New:** the staff can never enter with `/bunker join <faction>` | The bunker is loaded, then refused because it is loaded |
| **New:** `/bunker` alone breaks the command | The first word is read without checking that it exists |
| **New:** a visitor who left can come back after the person who invited them has gone | The invitation is removed under the wrong player |
| **New:** a player who never came in is told that they left | Every invited player gets the message |
| **New:** an upgrade doubles what is already in a machine | The new quantity is applied to the past |
| The bunker can be upgraded after level 13, and each time gives 1 $ | The price is −1 |
| A full inventory loses the production | The items are given without checking the space |
| `/bunker join` ignores the name | It takes the first invitation |

The Todoist also mentions a duplication in the chests of the bunkers. The reading of the code does not prove its cause. One inventory
for each chest, and its save with the world, remove the known ways to do it. It has to be tested in the game.

### Zones and bounties

| Bug | Cause |
|---|---|
| **New:** with an opponent in the circle, the larger faction never progresses in a free zone | The loss of the smaller faction is applied to the larger one: +3 seconds, then −4 |
| Three factions with a tie break the capture | The same line, without any faction in the lead |
| A player already there at 18:00 must go out and come back | Only the entry into the region is checked |
| Two zones that become free together: one waits | The loop stops after the first one |
| The gains ignore the maximum of the treasury | They are added without a check |
| The teleport can fail without a message, and is never paid | An old movement is still remembered, and the price is not read |
| **New:** the teleport always goes to the world `world` | The name is written in the code, so it is wrong on the new map |
| **New:** a zone can take the place of another one whose name starts the same way | The names are compared with "contains" |
| A bounty is never paid | The victim is taken for the killer |
| Two players without faction are treated as allies | Two empty names are equal |
| A death without damage gives an error | The cause of the damage is empty |

## Tests

Written before the code:

- **Roles:** each action with each role, and the transfer of the leadership.
- **Names:** length, characters, capitals and accents.
- **Treasury:** the maximum, two payments that cannot both pass, and no payment after a refusal.
- **Prices:** every price of the files can be paid with the maximum of the level it needs.
- **Bunkers:** each upgrade, a refused payment, a full inventory, and the production with a fake clock, before and after an upgrade.
- **Capture:** each row of the table of points, 18:00 and 20:00, three factions, the end after 7 days, and the participants.
- **Bounties:** the killer in the same faction, 6 days and 8 days after leaving, and no killer.
- **Storage:** on a real MariaDB, what is read is what was written, and a new name keeps everything.

What only a real server can show: the paste of a bunker and its duration, the names above the heads, the animation of the
zones, and two players in the same chest.

## Order of the work

One pull request for each step, each one tested alone:

1. Factions, treasury, perks, chat prefix and name tags.
2. Bunkers.
3. Capture zones.
4. Bounties.

## Decisions of the review

Answered by Alexis on 2026-12-23:

1. **The price of a perk is never above the maximum of its level.** Friendly fire goes from 8,000 $ to 5,000 $, and the skins from
   16,000 $ to 12,000 $.
2. **A new name costs half of the maximum of the treasury**, at every level. It is not free at level 0, so nobody can spam it.
3. **The perk of the skins is sold, and gives `csp.skin.Faction`** as today. See [Later](#later).
4. **A disbanded faction loses its money and the items of its bunker.** The confirmation lists them.
5. **The bunker keeps its 13 levels.** Levels 11, 12 and 13 only change the look: their schematics are different.
6. **The upgrade of a bunker is saved with the world**, tokens included, see
   [ADR 0001](../adr/0001-factions-are-saved-with-the-world.md).
7. **The player pays the teleport to a zone**, and it is refused in combat or infected.
8. **The 7 days of the bounties work both ways**, for the killer who left and for the target who left.
9. **A zone is a circle around its center**, created with one command.
10. **The bunkers stay in one world**, see [ADR 0002](../adr/0002-bunkers-share-one-world.md).

These details are accepted too:

- A name has at least 3 characters.
- The gain of the day is paid at midnight to the faction that owns the zone.
- A player who crosses the circle must stay in it one minute in total to be a participant.
- The warning before an upgrade or a new skin lasts 10 seconds.
- The bunker cannot be entered in combat.
- The staff can do everything in a bunker: enter from anywhere, even in combat, and use the chests and the machines (2026-12-24).

Chosen while coding the zones, to be confirmed in the review:

- A player more than 10 blocks above or below the center is not in the circle. Each zone has its own limit.
- Only the members in the circle at the end receive the experience.
- The bar at the top of the screen is shown only while a capture is possible or goes on.
- The hour between two teleports goes on when the server restarts. It is saved with the zones and the pockets, so a crash undoes a
  teleport, its price and its hour together.
- A zone deleted by the staff gives nothing to its owner.
- The mast of a zone still opens the menu of the faction that owns it.

Chosen while coding the bounties, to be confirmed in the review:

- The amount is chosen by steps, up to the pocket money of the player.
- The list to choose a target hides the reader and the members of their faction.
- When two former allies both left the faction in the last 7 days, the bounty is not paid.

## Later

- The permission of the faction skins, `csp.skin.Faction`, is written in the code, and `csp` is not installed any more. The first
  version keeps it. How a perk gives a skin has to be designed again, without a permission fixed in the code.
