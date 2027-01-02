# hub

What a player meets everywhere: the windows of the first connection, the main menu of the steward (intendant), the profiles, the sidebar and the
mentions of the chat. It also holds the planned restart and the commands of the staff. This module may use all
the others, and none of them uses it.

- Design: [RFC 0001, the hub module](docs/rfc/0001-hub-module.md), [RFC 0002, the staff mode](docs/rfc/0002-staff-mode.md),
  [RFC 0003, the build mode and the map updates](docs/rfc/0003-build-mode-and-map-updates.md)
- Decisions: [ADR 0001, the main menu is drawn in the title](docs/adr/0001-menu-drawn-in-the-title.md),
  [ADR 0002, the borders of the zones are drawn with displays](docs/adr/0002-borders-drawn-with-displays.md),
  [ADR 0003, the profile replaces the level and the bounties of the main menu](docs/adr/0003-player-profile.md)
- Diagrams: [architecture](docs/architecture.md)

## First connection

Before entering the world, a new player answers three windows: the language, the rules and the age. Only a missing answer is asked, so a
player who answered everything sees nothing. Each answer is written at once in `hub_players`.

| Answer | What happens |
|---|---|
| The rules are refused | The player is disconnected, and can come back |
| The player is too young | A window warns them, with a button to go back. If they confirm, they cannot enter any more |
| No answer in 8 minutes | The player is disconnected, and starts again at the missing window |
| The database is not available | The player is disconnected, because an answer that is not written does not count |

Only "old enough" or "too young" is stored, never the age. The settings are in `welcome` of `hub.yml`.

The rules are in `rules_fr.yml` and `rules_en.yml`, which need the same number of rules. To ask everyone to accept them again, add 1 to
`rules-version` in `hub.yml`. These files are read when the server starts.

| Command | Permission | What it does |
|---|---|---|
| `/rules` | `fireland.rules.read`, for everyone | Shows the rules again |
| `/age unblock <player>` | `fireland.age.manage` | Unblocks a player who said by mistake that they are too young. The question is asked again |

## Language

`/language fr`, `/language en` and `/language auto`, with the permission `fireland.language.choose`, which everyone has. `auto` follows
the language of the game, as for a player who never chose.

The choice changes the messages, the menus and the texts of the quests at once. It does not change the names of the items, because the
resource pack translates them. It is stored in `hub_players` and saved with the world.

## Main menu

| Command | Permission | What it does |
|---|---|---|
| `/hub`, `/intendant` | `fireland.hub.open` | Opens the main menu for the staff |
| `/hub open <player>` | `fireland.hub.open` | Opens it for a player. The console types it when they click on the steward |

It leads to the quests, the boosters, the auctions, the nests, the survivors, the faction and the profile.

- A player who loaded the resource pack sees the menu drawn: each card covers several slots, all clickable. The drawing also shows the
  money, the tokens and the level. Any other player sees a plain chest with the same buttons, see
  [ADR 0001](docs/adr/0001-menu-drawn-in-the-title.md).
- A player who can choose a nation sees this choice first. The button "Later" opens the main menu.
- The auctions are the ones of CrazyAuctions. The player has its permission only while `/ah` runs. Without this plugin, the button is
  not shown, and the log says it at the start. In the drawn menu, its card stays visible but does nothing.

## Profile

| Command | Permission | What it does |
|---|---|---|
| `/profile`, `/profil` | `fireland.profile.open`, for everyone | Opens the own profile |
| `/profile <player>` | `fireland.profile.open` | Opens the profile of a survivor of the list |

A profile shows the head of the survivor, the level, the nation, the faction, the date of arrival and the bounty.

![The own profile](docs/images/profile-own.png)

- The own profile leads to the levels, the choice of the nation, the faction and the **survivors**.
- The survivors are the connected players, and even disconnected the members of the faction of the reader and the wanted players.
  The connected ones come first. On each side, the wanted ones come first, on a red tile, from the largest bounty. A click opens
  their profile.
- A [bounty](../faction/README.md) is offered from the profile of a connected player, with a click on the head or on the button.
- A hidden player is shown as absent.

## Sidebar

The board on the right shows the money and the tokens, the bank, the state (infected, vaccinated with the time left,
thirsty, hungry or healthy), the stealth with "(Recherché)" for a player who has a bounty, and the level. It is read twice a second, and only a line that changed is sent. Money is
rounded down. Tokens that the database did not give yet are shown as `?`.

`/sidebar`, with the permission `fireland.sidebar.toggle`, which everyone has, hides it or shows it. The choice is kept in `hub_players`, saved with the world.

Each player has their own board, so it also receives a copy of the teams of the main one, with which
[faction](../faction/README.md) shows or hides the names above the heads.

Everyone reads the name of a player who is at most 4 blocks away, sneaking or not: on their own board, this player is in a
twin of their team that shows the names. The distance is `names` in `hub.yml`.

## Discord

`/discord` gives everyone the link of the Discord server. The link is in `messages_fr.yml` and `messages_en.yml`.

## Mentions in the chat

The name of a player in a message warns them: it is shown in color as `@Name`, and they hear a note.

- The `@` is not needed. After `@`, capital letters do not matter. Without it, they must match.
- It must be the whole name: `Bob` does not warn `Bobby`.
- `@everyone` warns everyone, with the permission `fireland.chat.everyone`. Without it, or without `@`, it is only a word.
- Only the players who receive the message are warned, with one note at most. The name of a hidden player stays a word.

## Planned restart

| Command | Permission | What it does |
|---|---|---|
| `/frestart <minutes>`, `/frs`, `/rs` | `fireland.restart.manage` | Plans a restart, from 1 to 1,440 minutes. It replaces the one already planned |
| `/frestart stop` | `fireland.restart.manage` | Cancels it |

Everyone sees a bar with the time left. It is green, then red for the last 15 seconds. A message comes at the beginning, then at the
moments of `hub.yml`. At the end, the players are disconnected and the server restarts.

The server needs a `restart-script` to start again, see [Upgrade to version 6](../docs/upgrade.md#planned-restart).

## Commands of the staff

| Command | Permission | What it does |
|---|---|---|
| `/n`, `/nv`, `/nightv`, `/nightvision`, `/vision`, `/vis` | `fireland.staff.vision` | Turns the night vision on or off, without a time limit |
| `/speedfly <0.1 to 10>`, `/fs`, `/sf`, `/flyspeed` | `fireland.staff.fly` | Changes the speed of the flight. Without a number, back to 1 |
| `/rename <name>` | `fireland.staff.rename` | Renames the item in the hand, with the colors `&`. Without a name, gives back the original one |
| `/stack` | `fireland.staff.stack` | Groups the same items of the inventory, up to the size of their stack |
| Elytra | `fireland.staff.boost` | Gliding with an empty hand accelerates, and more when sneaking |

## Staff mode

`/mod` lets a moderator watch the game without playing. They become a spectator, hidden from the players, and their inventory stays in
place. See [RFC 0002](docs/rfc/0002-staff-mode.md).

| Command | Permission | What it does |
|---|---|---|
| `/mod` | `fireland.staff.mod` | Enters the mode, at any moment. Inside, opens the list of the players |
| `/mod <player>` | `fireland.staff.mod` | Goes to a connected player and sees through their eyes, and enters the mode if needed |
| `/mod see <player>` | `fireland.staff.mod` | Inside the mode, opens the sheet of a player, connected or not |
| `/mod off` | `fireland.staff.mod` | Comes back to the place and to the game mode of before |

- Entering ends what the moderator was doing: combat, trip, parachute, vehicle, open menu, and their place in the group of a nest.
- They come back where they were. After a fall, it is the ground below. After a nest or a bunker, it is where its exit leads. If the
  place is lost, it is their respawn point.
- A disconnection, a stop or a crash ends the mode at the next connection.
- All the staff with the permission sees the moderators in the mode. Without the permission, the mode ends within a second.
- A left click on a player sees through their eyes, and follows them into the other worlds. Sneaking stops it. A right click opens their
  sheet.
- A player who loaded the resource pack sees these menus drawn, see
  [ADR 0013](../core/docs/adr/0013-cards-drawn-over-several-slots.md) of core. In the list, a player in combat has a red screen.
- The sheet shows the inventory and the state, read again twice a second. The buttons of the bank and of the backpack need
  `fireland.bank.see` and `fireland.backpack.see`. The money of a player who is not connected needs `fireland.money.others`.
- The items move between the sheet and the inventory of the moderator, under it, like in a chest: cursor, right click, Shift, double
  click, drag and keys of the hotbar. The player is not told. The end of the sheet puts the item of the cursor in the
  inventory of the moderator. A save leaves it there, and `HeldItems` of core saves it.
- The items of a player in the build mode are not shown, connected or not, because the ones of the creative mode must never enter the game.
- Inside the mode, every name is visible, with the faction, and a player in combat is red with a `⚔`. Nothing changes for the others.
- The line above the hotbar reminds of the mode, or gives the health, the item in the hand and the combat of the watched player.
- During the mode, the damage, the clicks, the shots and the changes of game mode are refused.

The sheet of a player who is not connected comes from `playerdata/<uuid>.dat`, the file that the server writes when they leave. It is
read off the main thread and never written. What the staff changes there waits in `hub_away_items`, saved with the world like the
inventory of the moderator, and is applied at the next connection of the player, before any other listener. If a slot does not have the
expected item any more, its change is not applied and the log gives the two items. An item that cannot be read shows a barrier, and the log of the server has the details.
What the player held on the cursor or in a workstation when they left is written under their state.

The return point is in the persistent data of the player, so the server saves it in the same file as the inventory and the position.

## Build mode

`/build` lets a builder work in creative mode in the world `build`, a copy of the real map, while the inventory of the game waits. The
updates of the real map follow, see [RFC 0003](docs/rfc/0003-build-mode-and-map-updates.md).

| Command | Permission | What it does |
|---|---|---|
| `/build` | `fireland.build.use` | Enters the mode, where the builder was the last time. Inside, opens the [menu of the zones](#zones) |
| `/build off` | `fireland.build.use` | Comes back to the place, the game mode and the inventory of before |
| `/build note <text>` | `fireland.build.use` | Leaves a floating text for the other builders |
| `/build note remove` | `fireland.build.use` | Removes the nearest one, within 10 blocks |

- It is refused in combat, in a nest, in a bunker, during a trip, in the staff mode, or dead.
- A disconnection, a stop or a crash does not end the mode. Losing the permission, or `/mod`, ends it.
- The world `build` is only entered and left with the mode, so no creative item reaches the game. The ender chests stay closed, and only
  the commands of `build.yml` work. A spectator can visit it without the mode.
- The potion effects wait with the inventory, and their time does not pass. The ones of the creative mode are lost at the end.
- A creature that a builder hits disappears. It does not die, so it gives neither money, nor experience, nor loot.
- What a builder receives during the mode, such as an item given by the console, is lost at the end like the rest of the creative inventory.
- An operation of WorldEdit has a limit of blocks while somebody plays, because the server waits for its end. It is in `build.yml`.

The inventory, the return point and the last place are in the persistent data of the player, so they are always from the same save as the
inventory that the builder holds. The potion effects are there too.

## Zones

A zone is a part of the world `build` that will reach the real map in one go. The line above the hotbar tells the builders in which one they
stand. Outside any zone, building is free, and nothing reaches the players.

![The borders of two zones, seen by a builder](docs/images/build-menu-borders.png)

`/build` in the mode opens everything a builder needs, without any name to type:

- **Inside a zone**, its sheet: go to it, send it for review with one click, change its size, copy the real map again. The reviewers have
  "Approve", "Refuse", which asks for a reason, and "Delete".
- **Elsewhere**, the list, in three tabs: the zones in progress with the ones to change, the ones to review, and the ones that are ready. A
  reviewer starts on the second one when something waits there.
- **Create a zone** gives a tool: a click on each of two opposite corners, even from far while flying, then a name. "Change the size" gives the
  same tool.

Each builder sees the borders of the zones within 64 blocks: a post in each corner, and a low wall. They are blue in progress, yellow to
review, red to change and green when approved. A button of the list hides them, for this builder only. They are never saved, so they never reach
the real map. See [ADR 0002](docs/adr/0002-borders-drawn-with-displays.md).

The commands do the same, and a few things more:

| Command | Permission | What it does |
|---|---|---|
| `/build zone create <zone>` | `fireland.build.use` | Creates a zone from the selection of WorldEdit |
| `/build zone resize <zone>` | `fireland.build.use` | Gives it the current selection. It must be submitted again |
| `/build zone go <zone>` | `fireland.build.use` | Goes to its middle |
| `/build zone check <zone>` | `fireland.build.use` | Counts the blocks that differ from the real map, inside and within 16 blocks around, and says [what it would break](#landmarks) |
| `/build zone refresh <zone>` | `fireland.build.use` | Copies the real map into the zone, after a confirmation because the work there is lost. The approved version does not change |
| `/build zone submit <zone>` | `fireland.build.use` | Asks for the review. The reviewers are told now, or at their next connection |
| `/build zone delete <zone>` | `fireland.map.publish` | Forgets the zone and its approval, which frees its place. The blocks do not change |
| `/map approve <zone>` | `fireland.map.publish` | Freezes the zone in a file, for the next update. It is refused if the zone [breaks something](#landmarks) |
| `/map approve <zone> confirm` | `fireland.map.publish` | The same, and accepts to lose loot chests |
| `/map import <zone>` | `fireland.map.publish` | Pastes the file `map/imports/<zone>.schem` in `build`, as a new zone |
| `/map refuse <zone> <reason>` | `fireland.map.publish` | Gives it back. Its builder reads the reason now, or at their next connection |

- A zone covers the whole height of the world, so only the two corners seen from above matter. Two zones never overlap, and a side has
  `zone-limit` blocks at most.
- The approved file is a photo: what the builders change later stays out of it, until a new approval.
- Refusing an approved zone takes it out of the next update. If it was submitted again after an approval, refusing it keeps the version approved
  before.
- The file has the blocks, the biomes, the frames, the paintings, the armor stands and the displays. It never has the notes, the creatures or
  the items on the ground.
- New limits need a new approval, so the zone leaves the next update.
- The copy is made one slice at each tick. A zone of 256 by 256 takes about 45 seconds and 200 MB of memory.

Everything is in the folder `map` of the plugin: `zones/<zone>.yml` for the limits and the state, `approved/<zone>.schem` for the photo, and `approved/<zone>.loot` for the links of its loot chests. They are
written at once, so a crash keeps them.

### Builds made outside the game

Put a schematic of WorldEdit in the folder `map/imports` of the plugin, then type `/map import` with its name. The name follows the rules of a
zone: small letters, digits, `-` and `_`.

- It is pasted where it was copied with `//copy`, so a build copied from `build` or from the real map comes back at the same place. The air of
  the schematic also replaces blocks, but what is above and below it does not change.
- It is refused over another zone, or if a side is longer than `zone-limit`.
- The zone is then in progress like any other one: the builders change it, submit it, and a reviewer approves it.
- To import a new version, delete the zone first with `/build zone delete`.

### Landmarks

The game puts more than blocks on the map. A zone that breaks one of these landmarks is not approved, and the list says where to look. What is
already broken on the real map is not counted.

| Landmark | Needs | During an update |
|---|---|---|
| Arrival of a safe zone, base, tutorial, heliport, trip to a capture zone | Room for a player, and a ground at most 3 blocks below | Does not move |
| Mast of a capture zone | Its glass, its wool and its banners, in any color | These blocks never change |
| Entrance of a nest | A solid block behind the frame | The frame stays |
| Note | Its block | Its text stays |
| Reader of a door | An iron door beside it | Copied like the other blocks |
| Container with items | The same type of container | It keeps its items |
| Loot chest of PhatLoots | A block that can give loot | The chests linked in `build` are linked on the map, and one that is gone is not linked any more |

- Only a loot chest can disappear, with `/map approve <zone> confirm`.
- The update checks again at the start, for example if a player filled a container since. A zone with a problem stays out of it and stays
  approved. The reviewers read its name, and the log has the details.
- `/map undo` does not check: items put in a container of the update are lost with it.
- In `build`, the name of each landmark floats at its place, except for the containers. A new landmark appears when its chunk loads again.
- To add a loot chest, a builder looks at it in `build` and types `/loot link <table>`. `/build zone refresh` copies the links of the real map.

## Real map

The worlds listed in `closed-worlds` of `build.yml` are closed to WorldEdit, to Axiom and to what is placed or broken by hand in creative
mode, for everybody, operators included. The armor stands, the frames and the paintings are closed like the blocks.

| Command | Permission | What it does |
|---|---|---|
| `/map open` | `fireland.map.publish` | Opens them for a maintenance. It is refused while a player who is not of the staff is connected |
| `/map close` | `fireland.map.publish` | Closes them again |

The map stays open after a restart, and each reviewer who connects is reminded of it.

### Updates

The approved zones reach the real map together, at the next restart. `/frestart` plans it as usual.

| Command | Permission | What it does |
|---|---|---|
| `/map publish <name>` | `fireland.map.publish` | Prepares an update with every approved zone, as they are now |
| `/map cancel` | `fireland.map.publish` | Forgets what the next restart had to do. The zones stay approved. Refused once the update has begun |
| `/map undo` | `fireland.map.publish` | Prepares the return to the map before the last update. It works once |

- The players wait outside while the map changes, and read why. The reviewers read the result at their connection.
- Only the blocks that are different change. The content of a container stays when the same type of container is still there. The entities
  created by the plugin stay too.
- A new container arrives empty, and so do a pot, suspicious sand and a furnace: a creative item never enters the game this way. What is only
  shown stays: the frames, the armor stands, the shelves, the campfires.
- A zone approved or refused after `/map publish` does not change what was prepared. Use `/map cancel`, then publish again.
- A published zone is in progress again, except if a newer version was approved or submitted.
- A player who had disconnected where there is now a wall comes back at the first free place above, or else at their respawn point.

Each update is in `map/updates/<name>`: `zones` has what it writes, and `before` what was there. The file `map/next` says what the next start
does, and the world remembers what was done last.

| Problem | What happens |
|---|---|
| The server is killed during the update | The next start does it again, from the same files |
| A file is damaged | Nothing changes, and the zones stay approved |
| An error stops the update in the middle | The map goes back to what it was, and the zones stay approved |
| This return fails too, for example with a full disk | Nobody enters. Correct the cause given in the log, then start again |

## Statistics

`hub` turns the events of the modules into facts for `analytics`, so these modules do not know each other. `/stats top` and
`/stats heatmap` accept these types:

| Type | Subject | Amount |
|---|---|---|
| `MONEY_EARNED`, `MONEY_SPENT` | The reason, such as `SHOP` | Money, always positive |
| `TOKENS_EARNED`, `TOKENS_SPENT` | The reason | Tokens, always positive |
| `LEVEL_REACHED` | | The level |
| `NATION_CHOSEN` | The nation, such as `STATE` | |
| `RANK_REACHED` | The nation | The rank |
| `QUEST_COMPLETED` | The quest, by its identifier | |
| `INFECTION_CAUGHT`, `INFECTION_CURED` | The infection, such as `MYCELIAL` | |
| `LEG_BROKEN` | | |
| `NEST_STARTED` | The nest and its difficulty | |
| `NEST_WON`, `NEST_LOST` | The nest and its difficulty | The duration, in seconds |
| `STASH_DUG` | What the stash hid | |
| `STAFF_ENTERED` | `IN_COMBAT` if the mode ended a combat | |
| `STAFF_LEFT` | | The time in the mode, in seconds |
| `STAFF_WATCHED`, `STAFF_READ` | The player who was watched, or whose sheet was opened | |
| `STAFF_TOOK`, `STAFF_GAVE` | The player and the item, such as `Name: M4A4` | The quantity |

The player of the `STAFF_` facts is the moderator. An item counts once the cursor is empty: one that only changes its slot is not
kept.
