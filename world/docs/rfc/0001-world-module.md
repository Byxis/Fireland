# RFC 0001: the world module

- Status: accepted
- Date: 2026-12-23

## Goal

Two things:

1. **Empty `src`.** Give an owner to each of its 162 classes, so that only the class that starts and links the modules remains.
2. **Design `world`**, the module of the places of the map: safe zones, respawn, pass doors, heliport, notes, seats, night, ambience
   and protected blocks. The rules are the ones decided in the features document, and their values move to configuration files.

Left out, for a later version: the real map of the heliport with a price by distance (6.4.0), and the doors opened by a puzzle or a
lockpick.

## What remains in src

The number of classes is in brackets. "Not in its RFC" means that the rule has an owner, but that its document does not describe it yet.

| Today | Goes to | Note |
|---|---|---|
| `player.shop` (5), `player.workshop` (9) | `trade` | |
| `player.discretion` (6), `player.pvpmanager` (2), `player.protection` (1) | `survival` | |
| `player.items`: infection (10), backpack (2), lamp, parachute, compass, fall damage | `survival` | Except the first join of `Compass`, for `world` |
| `player.items.ItemDurability` | `survival` | Not in its RFC. The durability is read from the description of the item |
| `player.packet` (1) | `survival` | The red border of the screen. Only the infection and the low health use it. `openDoor` is never called |
| `faction.faction` (10), `faction.bunker` (5), `faction.zone` (10), `player.primes` (2) | `faction` | Capture zones and bounties included |
| `faction.essaim` (27) | `nest` | The English name of the essaims in the code |
| `player.intendant`: bunker, color, faction, perks, bounty, players and zones menus (7) | `faction` | Each module owns its menus, like `LevelMenu` in `progression` |
| `player.intendant.menu.MenuEssaim` | `nest` | |
| `player.intendant`: command, `Manager`, `MenuIntendant` (3) | `hub` | Only the main menu, which opens the ones of the modules |
| `player.scoreboard` (3) | `hub` | The faction gives the color and the visibility of a name |
| `event.ChatListener` | `hub` | The mentions `@name` and `@everyone` |
| `fireland.restart` (3) | `hub` | |
| `fireland.statistics` (2) | `hub` | Listeners that turn the events of the modules into facts |
| `command.DiscordCommand`, `PluginMessage`, `NightVision` (3) | `hub` | |
| `command.Rename`, `SpeedFly`, `Stack` (3) | `hub` | Kept. `/stack` stays the one of Fireland, not of WorldGuard |
| `command.FirelandCommand`, `fireland.Save` (2) | Deleted | Each module saves with the world. `/fireland reload` only reloads the essaims and the bounties |
| `event.WorldGuardEvent`, `DoorPass`, `Join`, `Menu`, `Stairs`, `AmbientSound` (6) | `world` | |
| `event.InteractionManager`, `PreventCrafting`, `WorldGeneration`, `EntitySpawn`, `SilverfishSilent`, `CobwebDamage` (6) | `world` | |
| `player.PlayerRespawn`, `player.items.notes` (3 in all) | `world` | |
| `event.PlayerManager` | Split | Item frames and iron doors: `world`. Health of a player on a right click: `survival`, not in its RFC. Return from the essaim world: `nest` |
| `event.VillagerInteraction`, `UtilitaryMerchantHandler` (2) | Deleted | Replaced by the NPCs of CommandNPC |
| `event.TimeAlive` (1) | Deleted | Writes a play time that nothing reads. The statistics record the sessions |
| `event.SaveEvent` (1) | Deleted | Saves the chests of the bunkers. `faction` saves them with the world |
| `fireland.ConfigManager`, `HashMapManager`, `db` (4 in all) | Deleted | With the last class that uses them |
| `player.PlayerAddonsEnabler`, `player.items.ItemEnabler` (2) | Deleted | Each module starts its own parts |
| `fireland.utilities` (12) | Deleted | Replaced by `Messages`, `Menu`, `ItemCatalog` and `Travel`, described below |
| `fireland.Fireland` | Stays | Starts and links the modules, without any rule |

`Fireland` also runs loops with rules inside. The night and the protection go to `world`. The broken legs, the masks, the heartbeat and
the red border under 7 points of health go to `survival`, where the last two are not in the RFC. The elytra boost, written for two
names, goes to `hub` with the permission `fireland.staff.boost`.

The files follow their code: `items.yml` goes to `items`, `essaim.yml` to `nest` and `zone-capture.yml` to `faction`.
`playerdb.yml`, `playerEnderchest.yml`, `jetonsdb.yml`, `notes.yml` and `factiondb.yml` are deleted from the sources. The last one is the
configuration of a punishment plugin, copied there by mistake. `config.yml`, `plugin.yml` and the two files of messages stay.

`hub` is a new module, the English name already chosen for the intendant. It may use all the other modules. It needs its own short RFC, which also covers the windows of
the first connection (language, rules, age).

## Borders

`world` never uses `faction`, `nest` or `trade`, and they never use it. The main class links them with a function when an answer is
needed, as it already does for `progression` and the infection.

| Question | Who answers | Who asks |
|---|---|---|
| Is this player in a safe zone? | `SafeZones` | `faction`, to enter a bunker. `survival`, because a shot in a safe zone attracts nobody |
| Where does this player come back to? | `RespawnPoints` | `faction` and `nest`, when the place where the player came from is unknown |
| Is it a blood moon in the main world? | `isBloodMoon()`, in the ambience part | `nest`, because its difficulty "Lune de Sang" only starts during one |
| Is this player infected, or in combat? | `survival` | `world`, directly |
| Can these two players fight? | One rule, linked by the main class | `survival`. `world` only answers "not if one of them is in a safe zone or protected" |

- **Capture zones** belong to `faction`, as the accepted plan says. They share nothing with the safe zones except WorldGuard.
- **Bunkers and essaims** happen in their own worlds. A door, a night message or a protected block of this module does not exist there,
  except if the world is listed in the files below.
- **Merchants** belong to `trade`. Only the opening of the heliport by an NPC is here.

Two tools are needed by several modules, so they belong to `common`. The first module that needs one writes it.

| Class | Role | Used by |
|---|---|---|
| `Travel` | Waits some seconds without moving, checks one last time, then teleports | Heliport, capture zones, essaims |
| `Protections` | Makes a player invulnerable until a date. If there are two, the latest end wins | Exit of a safe zone, exit of an essaim |

## Design

### Parts

Each part is a package with its own rules and its own listener. They do not call each other, except `respawn`, which listens to
`safezone`.

| Package | Content |
|---|---|
| `safezone` | The zones, the protection at the exit |
| `respawn` | The last safe zone visited, the base of each nation, the first join |
| `door` | The four passes and the hand readers |
| `heliport` | The destinations and their menu |
| `note` | The notes placed on the map |
| `ambience` | The night, the blood moon, the ambient sounds, the seats |
| `protection` | The blocks, the creatures and the crafts that are blocked |

### Safe zones

A region of WorldGuard whose name starts with `safe-zone_` is a safe zone.

- No player can hurt another one if one of the two is in a safe zone, even with an arrow or a weapon fired from outside.
- Leaving gives 30 seconds of protection. The player takes no damage and cannot hurt a player. A message comes at the beginning, at
  15 seconds and at the end.
- Coming back, or changing to creative mode, ends the protection.
- The auctions (`crazyauctions.sell`) are open only inside.

WGRegionEvents announces an exit before the player has moved, and also when the player disconnects. So the event only asks for a check
at the next tick, and the real position decides. The same check runs when a player joins.

The permission of the auctions is given by Paper for the time of the visit, and never written in LuckPerms.

### Respawn

1. The last safe zone visited, except if it belongs to the enemy nation.
2. Otherwise, the base of the nation.

This is true wherever the player dies, also in an essaim. Each safe zone has an arrival point in `safe-zones.yml`. The four positions
written in the code today disappear.

The first join sends the player to the world of the tutorial with a compass, as today. The tutorial is only a place where the player is
teleported. A real tutorial will be designed later, in its own RFC.

After the tutorial, the player arrives in a safe zone drawn at random, except those of a nation. Today it is always the same one, and the
teleport is not made by the code of Fireland. What makes it has to be found on the server and replaced, with a line in `docs/upgrade.md`.

### Pass doors

A reader is a block fixed to a wall, next to an iron door.

| Reader | Opens with | Level | Open for |
|---|---|---|---|
| `DEAD_TUBE_CORAL_WALL_FAN` | `green_pass` | None | 10 seconds |
| `DEAD_BRAIN_CORAL_WALL_FAN` | `blue_pass` | 25 | 10 seconds |
| `DEAD_BUBBLE_CORAL_WALL_FAN` | `yellow_pass` | 50 | 10 seconds |
| `DEAD_FIRE_CORAL_WALL_FAN` | `red_pass` | 75 | 10 seconds |
| `DEAD_HORN_CORAL_WALL_FAN` | An empty hand, out of combat and not infected | None | 2 seconds |

The door opens 2.5 seconds after the click, with its second half if it is a double door. The pass is not used up, and only the exact
color works. The pass is recognized by the catalog, so an ordinary music disc no longer opens anything. The levels stay in `levels.yml`.

```mermaid
flowchart TD
    click["Right click on a reader"] --> allowed{"Level, then pass or hand accepted?"}
    allowed -- no --> refuse["Refused, with the reason"]
    allowed -- yes --> found{"Iron door next to it?"}
    found -- no --> log["The log gives the position of the reader"]
    found -- yes --> open["Opens after 2.5 seconds"]
    open --> close["Closes after the last opening ends"]
```

### Heliport

Four destinations at 500 $, in `heliport.yml`: city center, north-east zone, south zone and military base. The travel takes 15 seconds
without moving. The money, the combat and the infection are checked at the click, each second of the wait and at the arrival. The payment
happens in the same tick as the teleport, just after it, so nothing is paid if another plugin refuses the teleport.

### Notes

A right click on a `SMALL_AMETHYST_BUD` opens its text as a book. The staff places the block, and a window opens to write the French and
the English text. Without an English text, the French one is shown. `/fnote` opens the same window for the note that the staff member
looks at. A page is cut between two words.

### Ambience

- **Night:** from 12500 to 23000 ticks. The nightfall and the sunrise are announced with a title and a sound. When the moon is full, one
  night out of eight, the blood moon is announced instead. MythicMobs already makes the infected stronger on that night.
  `isBloodMoon()` is true from the nightfall to the sunrise of that night. It reads the time of the main world, on the main thread, so it
  is also right after a restart or a change of the time.
- **Ambient sounds:** every 100 seconds, one chance in ten by day and three in ten by night, the same draw for everybody. `/ambientsound`
  turns them on or off, and they are on by default.
- **Seats:** a right click with an empty hand on the lower half of a staircase, less than 1.5 blocks away. The seat disappears when the
  player stands up, and is never written in the files of the world.
- **Loot sounds:** the blocks used as a container play their sound when they are opened.

### Protected blocks

These rules do not apply in creative mode, except those of the creatures and of nature.

- The furnaces, anvils, beds, barrels, hoppers, brewing stands, flower pots, smithing tables, stonecutters, looms, cartography
  tables and the other blocks of `world.yml` do nothing on a right click. A family counts as a whole: every color of shulker box, every state of an anvil.
- The crafts of Minecraft are refused.
- An item frame cannot be broken, also with an arrow or an explosion. An iron door on the ground disappears instead of being picked up.
- The phantoms and the pillagers never appear, and the silverfish are silent.
- The vines do not spread, and the corals do not die.
- A cobweb hurts a player by half a point each second.

### Files

| File | Content |
|---|---|
| `safe-zones.yml` | Each zone: region, nation, arrival. The base of each nation, the length of the protection, the first join |
| `doors.yml` | The worlds with doors, each reader with its pass and its duration |
| `heliport.yml` | Each destination: position, price, icon, name in both languages. The length of the travel |
| `world.yml` | The worlds with a night message, the ambient sounds, the blocked blocks and creatures, the loot sounds |

A mistake stops the start, with the name of the file and of the wrong value. A world or a region that does not exist only writes a
warning, because another plugin may load it later. What needs it is off until then.

### Tables

| Table | Content |
|---|---|
| `world_players` | Last safe zone, ambient sounds on or off, first join done |
| `world_notes` | World, position, French text, English text |

`world_players` is a session of `core`, saved with the world. A note is written at once, because it belongs to nobody. Nothing is copied
from the old files: the players start from zero, and the positions of the notes are those of the old map.

### Events

`SafeZoneEnteredEvent`, for `respawn` in this module. Nothing else reacts to this module today, so it publishes nothing else.
`Reason.TRAVEL` already records what the heliport earns.

### Commands

| Command | Permission | Who | What it does |
|---|---|---|---|
| `/heliport` | `fireland.heliport.open` | Administrators | Opens the heliport anywhere |
| `/heliport open <player>` | `fireland.heliport.open` | The console, for the NPCs | Opens it for a player |
| `/safezone send <player>` | `fireland.safezone.send` | The console, at the end of the tutorial | Sends a player to a safe zone drawn at random |
| `/fnote` | `fireland.note.edit` | Staff | Writes the note in front of the player |
| `/ambientsound` | `fireland.ambience.sound` | Players | Turns the ambient sounds on or off |

`/menu` still opens the heliport. The nine NPCs that open it change like the bankers: `heliport open %name` typed by the console. The
pull request with the code adds these lines and the permissions to `upgrade.md`.

## Bugs of version 5

Found by reading the code. None was tried in the game.

| Bug | Cause | In version 6 |
|---|---|---|
| "You are no longer invincible" is shown at each connection | The time is set to 0 at the join, and 0 means "just ended" | Only after a real protection |
| A player who connects in a safe zone is considered outside | The join erases the state after WGRegionEvents set it | The position is checked |
| A player who disconnects in a safe zone is saved as invulnerable | The disconnection counts as an exit | It does not |
| Going from one safe zone to another that touches it gives a protection | Only the region left is looked at | The real position decides |
| A crash in a safe zone leaves the right to sell outside | The permission is written in LuckPerms | It exists only during the visit |
| A protected player can hurt with an arrow | Only a direct hit is refused | One rule for every fight |
| An arrow breaks an item frame | Only a direct hit is refused | Every cause is refused |
| `playerdb.yml` is written on the main thread each second for each protected player | The time left is stored in the file | A date in memory |
| A hand reader lets the infected in | It reads the infection in `playerdb.yml`, and it is in `config.yml` | `survival` answers |
| A reader fixed beside the lower half of a door fails | The block under the door is treated as a door | Both halves are found from any one |
| A hand reader says "place your hand" when no door is found, and nothing when an item is held | The two cases are swapped | The right message |
| The heliport is free with the shipped file | The prices are missing in `config.yml` | A missing price stops the start |
| Moving is sometimes accepted during a travel | The movement is a flag erased one second later, and by a turn of the head | The position is compared with the first one |
| A travel changes the length of the titles of everybody | A command aims at `@a` | Only the traveler |
| The travel continues after a disconnection | Nothing stops it | It stops |
| The sunrise is not announced after a blood moon | The state "night" is only set by an ordinary night | Two states, day and night |
| The ambient sound plays each time by day | Missing parentheses around the draw | The draw works by day |
| The ambient sounds are off by default | An absent value means off | On, as decided |
| The night fails each two seconds if the world `essaim` is missing | Its name is written in the code | A list in `world.yml` |
| `/fnote` without a text fails | The first word is read without a check | A window |
| Two worlds share the same note | The world is not stored | It is |
| Two players share a seat, and some seats work from far away | Two positions compared as objects, and a height compared with an X position | Compared by value |
| Opening a loot in `PURPUR_STAIRS` also seats the player | It is a staircase | A loot is never a seat |
| A seat stays after a crash | It is saved with the world | Never saved |

## Edge cases

| Case | What happens |
|---|---|
| **Safe zones** | |
| A player in combat enters | Allowed, and the combat continues to be counted |
| The player leaves and comes back several times | Each exit gives 30 new seconds, as today |
| The player dies, or disconnects, while protected | The protection is lost |
| The player leaves for an essaim or a bunker | No protection, because the protection only exists in the worlds of `safe-zones.yml` |
| The player goes from a safe zone to outside with the heliport | Protected for 30 seconds at the arrival, as today |
| A safe zone is not in `safe-zones.yml` | It protects, but nobody respawns there. The log says its name once |
| **Respawn** | |
| The player changes nation, and their last zone belongs to the enemy | The base of their new nation |
| A neutral player | Any safe zone. Before the first one, the neutral base |
| The zone was removed from the file | The base of the nation |
| **Doors** | |
| A second player uses the reader while the door is open | The 10 seconds start again |
| Several clicks during the 2.5 seconds | Only the first one counts, for each door |
| A player without a pass follows another one | Allowed |
| The pass is thrown away, or the player leaves, during the 2.5 seconds | The door opens anyway |
| The door is broken while it is open | Nothing is put back |
| The server stops while a door is open | It is closed before the stop |
| The server crashes while a door is open | It is closed when its chunk loads, because the chunk remembers its open doors |
| **Heliport** | |
| The player moves, dies, disconnects, is infected, or enters combat | The travel stops, and nothing is paid |
| The player only turns the head | The travel continues |
| The money is spent during the wait | The travel stops, and nothing is paid |
| Two clicks, or another travel already started | Only the first one counts |
| Creative or spectator mode | Free and immediate |
| **Notes** | |
| The text is empty | The book says that the note cannot be read |
| The window is closed without saving | The old text stays |
| A player in survival or adventure mode breaks the block | Refused |
| The note is broken by the staff | Its text is deleted |
| The note is removed by WorldEdit | Its text stays, and comes back if a note is placed there again |
| **Ambience** | |
| The staff changes the time | Announced if it goes from day to night, or the other way |
| The server starts at night or by day | No announcement |
| The seat is taken, or its block is broken | Refused, or the player stands up |
| A player disconnects while seated | The seat disappears |
| **Protected blocks** | |
| A blocked block is used by a bunker, such as the smoker | `faction` handles its own click. The block of Minecraft stays closed |

## Tests

Written before the code. The rules receive the clock, the dice and the position, so most tests need no server.

- **Safe zones:** each exit and each entry, the messages at 30, 15 and 0 seconds, two zones that touch each other, and a disconnection.
- **Respawn:** each nation with a zone of each side, a removed zone, and no zone.
- **Doors:** each pass on each reader, one level before and at the level, both halves of a simple and of a double door, and the timer that
  starts again.
- **Heliport:** each refusal leaves the money unchanged, and so does a refused teleport.
- **Night:** a full cycle of eight nights, a change of the time, and a start at each moment. `isBloodMoon()` at each limit of the night.
- **Ambient sounds and notes:** each draw at its limit, and a page cut in the middle of a word.
- **Files:** each kind of mistake, and the shipped files are valid.
- **Storage:** on a real MariaDB, what is read is what was written.

What only a real player can show: WGRegionEvents and WorldGuard together, the NPCs, the sounds, the seats, and the doors of the map.

## Order of the work

The order of the pull requests, once the RFC is accepted. `faction`, `nest`, `survival` and `trade` do not wait for this module.

1. The module, with the notes, the ambience and the protected blocks. They need nobody.
2. The safe zones and the respawn.
3. The doors and the heliport, after the combat and the infection of `survival`.
4. The deletion of what the table above gives to nobody, after the last module.

## Decisions of the review

- **`hub`:** a new module for the main menu, the scoreboard, the chat, the restart, the first connection and the commands of the staff. It
  may use all the others, and only `Fireland` stays in `src`. This replaces the earlier choice of one package for each in `src`.
- **Tutorial:** it stays as it is for now. A real one comes later, in its own RFC. The player then arrives in a safe zone drawn at random,
  except those of a nation, and no longer always in the same one.
- **Villagers:** the ones recognized by their name, such as "Banquier" or "Héliport", and the merchant that makes every villager invisible
  are deleted. The server already uses the NPCs of CommandNPC for the shops, the bank and the heliport.
- **`/stack`, `/rename` and `/speedfly`:** they stay, in `hub`. WorldGuard has a `/stack` too, so the test server must show that the
  command runs the one of Fireland.
- **Notes:** they have a French and an English text. The French one is shown when the English one is missing.

## Open questions

**The new map.** The positions of the bases, the safe zones and the heliport, and the nation of each safe zone, will be needed before the
opening. They are only values in the files, so the code does not wait for them.
