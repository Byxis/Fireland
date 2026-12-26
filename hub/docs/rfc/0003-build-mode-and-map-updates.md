# RFC 0003: the build mode and the map updates

- Status: draft
- Date: 2026-12-24

## Goal

Two things that work together:

1. **`/build`** lets the builders work in creative mode, with WorldEdit and Axiom, on a copy of the map. Their inventory waits for them.
2. **Map updates** bring the approved zones to the real map, all at once, at a restart. The players then discover a real update with a
   name, instead of small changes every day.

Left out:

- the map of the opening. It replaces the old one by hand, as a whole folder, and its copy becomes the first world of the builders;
- the content of the zones: assets, ideas and builds;
- a client mod of our own. [Axiom and the notes already do this work](#information-for-the-builders).

The choices of Alexis are in [Decisions of the review](#decisions-of-the-review).

## In the game

### From an idea to the players

```mermaid
flowchart LR
    create["<b>Create</b><br/>a zone in the<br/>world build"] --> build["<b>Build</b><br/>as long as needed"]
    build --> submit["<b>Submit</b><br/>the zone is checked"]
    submit --> review{"Byxis or Fyrelix"}
    review -- refuse, with a reason --> build
    review -- approve --> file["<b>Frozen</b><br/>the zone becomes a file"]
    file --> publish["<b>Publish</b><br/>a name for all<br/>the approved zones"]
    publish --> restart["<b>Restart</b><br/>the real map changes"]
```

An approved zone is a file, a photo of the zone at this moment. The builders can already work on the next version of the place: only what was
approved will reach the players.

### Commands of the builders

Permission `fireland.build.use`.

| Command | What it does |
|---|---|
| `/build` | Enters the mode, where the builder was the last time. Inside, opens the menu of the zones, see [Zones](../../README.md#zones) |
| `/build off` | Leaves the mode |
| `/build zone create <zone>` | Creates a zone from the selection of WorldEdit |
| `/build zone resize <zone>` | Gives it the current selection |
| `/build zone go <zone>` | Goes there |
| `/build zone check <zone>` | Counts the blocks that change, and lists the [problems](#what-lives-in-a-zone) |
| `/build zone refresh <zone>` | Copies the real map into the zone, after a maintenance. It asks for a confirmation, because the work in the zone is lost |
| `/build note <text>` | Writes a floating text where the builder stands. `/build note remove` removes the nearest one |
| `/build zone submit <zone>` | Asks for the review. The reviewers connected are told, the others at their next connection |

### Commands of the reviewers

Permission `fireland.map.publish`, for Byxis and Fyrelix. One of the two is enough.

| Command | What it does |
|---|---|
| `/map approve <zone>` | Freezes the zone. Refused if the check finds a problem |
| `/map refuse <zone> <reason>` | Gives it back to the builders |
| `/map publish <name>` | Prepares the update with every approved zone. The next restart applies it |
| `/map cancel` | Cancels it, before the restart. The zones stay approved |
| `/map undo` | Prepares the return to the map before the last update, also for the next restart |
| `/map open` and `/map close` | Opens the real map to WorldEdit and Axiom during a maintenance, then closes it |
| `/map import <zone>` | Pastes a build made outside the game in `build`, as a zone to review |

The restart is the one that exists already, `/frestart`. Publishing does not start it, so an update of the plugin and one of the map can
arrive together.

### Entering and leaving

The builder arrives in the world `build` in creative mode with an empty inventory. Their own things are set aside, and come back with
`/build off`, at the place where they entered.

- **Refused** in combat, in a nest, in a bunker, during a trip, or dead. Unlike the staff mode, building can wait.
- **A disconnection or a restart** does not end the mode. The builder comes back where they were building.
- **Every name** is visible in the world `build`, at any distance the game allows.
- **The line above the hotbar** gives the zone where they stand. Outside any zone, it says that nothing there will be published.

The builders are free in the whole world `build`: a zone is what leaves for the real map, not a fence. A build often goes over its limits,
and a mistake there never reaches the players. The check also counts what differs from the real map within 16 blocks around
the zone, so a forgotten piece of road or tree is seen before the approval.

### What the players see

Everything has changed at once. During the restart, nobody can enter before the last block is placed. The plugin announces nothing: the
reviewers write the announcement on Discord themselves. The name of the update is only for the staff.

## Design

### Where the builders work

| | Real map, as before | World `build`, same server | Second server |
|---|---|---|---|
| What the players see | Small changes every day | One update | One update |
| Lag of a large operation | For the players | **For the players**, so it needs [limits](#limits-while-players-are-connected) | None |
| Inventory in creative mode | Mixed with the one of the game | Set aside | Not concerned |
| To install and to pay | Nothing | The size of the map a second time on the disk | A server, with its plugins and its updates |
| Talk with the players and join them | Yes | Yes, with `/build` | No |

**Chosen: the world `build`, on the same server.** It costs nothing more. An update is only a folder of
files, so moving the builders to a second server later changes nothing in the rest.

### How a zone reaches the real map

| | Files of the world replaced | Region by region while people play | Differences placed at a restart |
|---|---|---|---|
| Unfinished places | All published with the rest | Not published | Not published |
| Players inside | None | Can be stuck in a wall | None |
| What lives there | Lost | Kept, with care | Kept, with care |
| Feeling of an update | Yes | No, it appears bit by bit | Yes |
| Used for | The map of the opening | Nothing | **Every update after it** |

**Proposed: the differences, at a restart.** The plugin compares each block of the file with the real map, and only writes the ones
that are not the same. It is much faster than pasting everything, and a chest or a door that did not change is never touched.

### Path of an update

```mermaid
sequenceDiagram
    participant Reviewer
    participant Files as Folder map
    participant Start as MapUpdater, at the start
    participant World as Real map

    Reviewer->>Files: approve: the zone becomes a schematic
    Reviewer->>Files: publish "Harbor": the zones become one update
    Note over World: planned restart
    Start->>World: is "Harbor" already written there?
    Start->>Files: saves the zones as they are now, for undo
    Start->>World: writes the differences, a few columns for each tick
    Start->>World: complete save
    Start->>World: writes "Harbor", then saves again
    Note over Start: the players can enter
```

Everything is in `plugins/Fireland/map`: `zones/<zone>.yml` for the limits and the state, `approved/<zone>.schem`, and
`updates/<name>/` with its zones and what was there before. A file is written under another name, then renamed, so it is
complete or absent.

### Crash rule

- **During the update:** the name of the update is not written on the world, so the next start does it again. The blocks already placed are not
  different any more, so it continues where it stopped, whatever was saved.
- **The files for `undo`** are written before the first block, and never replaced by a second try. Otherwise they would hold a map
  that is half new.
- **Players:** nobody is connected, so no inventory changes during the update.
- **Builder:** the inventory set aside is written in the persistent data of the player, in the same file as their creative inventory and
  their position. One file is always from one moment: an inventory is set aside or in place, never both and never lost.
- **World `build`:** a crash brings it back to its last save, like the real map. An approved zone is a file, so it stays.

### What lives in a zone

The blocks are not the only thing on the map. Each module gives its landmarks: a name, a place, and what it needs there. The check of a zone compares
them with the build, and a zone with a problem cannot be approved.

| On the map | Who knows it | During an update | Problem found by the check |
|---|---|---|---|
| Loot chests | PhatLoots, by position | The times of each player stay. The chests linked in `build` are linked at the same place, and a chest that is gone is unlinked | A linked chest has no block any more. The reviewer can confirm that it is wanted |
| Items in an ordinary container | The world | A container of the same type at the same place is never touched | A container with items disappears |
| Entrance of a nest | `nest`, hidden data of the frame | A frame with hidden data is never removed nor copied | The block behind the frame disappears |
| Doors with a pass | `world`, by their blocks | Copied like any block. They are closed at a restart | A reader has no iron door beside it |
| Safe zones, and other regions | WorldGuard, by position | Not touched | The arrival of a safe zone is not free |
| Capture zones | `faction`, `zones.yml` | The glass and the banners of the mast are not touched, because they show the owner | The mast or the arrival of the trip is not free |
| Heliport, bases, tutorial | `world`, their files | Not touched | The arrival is in a wall, or above a hole |
| Notes | `world`, by position | Not touched | The block of a note disappears |
| Places of the quests | `progression`, `quests.yml` | Not touched | None, because a quest place is an area |
| Buried stashes | `world`, displays of the plugin | An entity with hidden data of the plugin is never removed nor copied | None |
| Frames, paintings, armor stands and displays of the decor | The world | Removed, then copied from the zone | None |
| Villagers, NPCs, holograms, creatures, items on the ground | The world, and other plugins | Neither removed nor copied | None |

To move a landmark, the staff uses its usual command after the update, such as `/zone set` or `/essaim frame`. Only the loot chests are moved
by the update itself, because there are hundreds of them.

### The mode

- **A creative inventory never leaves `build`.** Every teleport to another world is refused, except the one of `/build off`. Ender chests
  do not open there, and nothing goes from `build` to the real map except blocks and decor.
- **The commands of the game are refused** inside: shops, bank, tokens, bunkers, backpacks, trips. The allowed ones are those of WorldEdit,
  Axiom, `/build`, `/map`, `/mod` and the private messages. The list is in `build.yml`.
- **The health, the hunger, the thirst, the infection and the experience** stay on the player. The modules already leave a player in creative
  mode alone.
- **`/mod` from `build`** ends the build mode first, as it ends a combat or a trip.

### Closed real map

WorldEdit and Axiom are refused in the worlds listed in `build.yml`, for everybody, operators and reviewers included. Otherwise a repair
made on the real map would be erased by the next update of the same zone. An urgent repair is made in `build`, then published with a
short restart.

- **WorldEdit** asks the plugin before each operation, with `EditSessionEvent`. A permission limited to one world would not stop an operator.
- **Axiom** asks too, with `AxiomModifyWorldEvent`. Its setting `whitelist-world-regex` would do the same, but it could not follow
  a maintenance.
- **By hand,** a block placed or broken in creative mode is refused in the same way.

**During a maintenance**, such as the work before the opening, a reviewer types `/map open`. The real map is then open to those who can already
edit it, until `/map close`. The choice is kept after a restart, and each reviewer who connects is reminded that the map is open.
`/map open` is refused while a player without a staff permission is connected.

After a maintenance, `build` is late. `/map close` says it, and there are two ways to catch up: `/build zone refresh` for one place, or a new
copy of the whole folder after a large work.

### Axiom on the server

Read in the plugin AxiomPaper 6.0.1 for Minecraft 1.21.10, of September 2026, and in its documentation:

| Subject | What it does | What we set |
|---|---|---|
| License | The free access to a multiplayer server is for non-commercial use. A server that earns money needs the commercial license, which also brings the annotations with several players. The first use on a server gives 30 days | The free access: Fireland is not commercial any more. It is asked on the Discord of Axiom, for 90 or 180 days, then renewed |
| Permissions | `axiom.default` opens the tools. An operator has everything | The group of the builders gets `axiom.default`, `axiom.entity.*` and `axiom.blueprint.*`, with the LuckPerms context `world=build` |
| Worlds | `whitelist-world-regex` closes the other worlds to its edits, also for the operators | Nothing: the plugin [answers instead](#closed-real-map) |
| Zones | It follows the regions of WorldGuard, except for a player who bypasses them | Nothing: the builders are free in `build` |
| Speed | `block-buffer-rate-limit` limits the blocks sent each second, and `limits` changes it for a group | A value measured with the players connected |
| Blueprints | `blueprint-sharing` shares the assets with every builder, from the folder `blueprints` of the plugin | `true` |
| Annotations | `allow-annotations` keeps texts, lines and boxes drawn in the world, seen only with the mod | `false`: its documentation gives them to the commercial license. `/build note` replaces them |

The game mode and the teleport of Axiom do not look at its list of worlds. The context `world=build` closes them elsewhere, and
the mode refuses the two events inside, because they would leave it without giving the inventory back.

### Information for the builders

- **Instructions on the spot:** `/build note`, such as "a burnt truck here". It is a display with hidden data of the plugin, so it is never
  published. Everybody in `build` reads it, without any mod.
- **Landmarks:** in `build`, the name of each landmark floats at its place, only for the builders: loot chest and its table, entrance
  of a nest, arrival of a trip. They see what they must not cover.
- **Where the map is empty:** the heatmaps of `/stats` already show where the players never go. They tell which zone to build next.

### Builds made outside the game

A schematic put in `map/imports/<zone>.schem`, with its position, enters with `/map import <zone>`. It is then a zone like any other: the
builders change it in `build`, and a reviewer approves or refuses it. A single asset goes in the blueprints of Axiom instead.

### Limits while players are connected

WorldEdit works on the main thread: on the test server, it wrote about 400,000 blocks a second, so an operation of one million stops the game
for more than two seconds. While someone plays outside `build`, an operation is limited to 100,000 blocks. With nobody else connected, there is
no limit. The size is in `build.yml`.

The world `build` is saved with the others, so a large edit makes the next save longer. This is measured before the opening of the mode.

### Parts

Two packages of `hub`, the only module that may read all the others.

```mermaid
flowchart TD
    buildCommand["<b>BuildCommand</b><br/>/build"] --> mode["<b>BuildMode</b><br/>Enters, leaves, who is inside"]
    mode --> aside["<b>InventoryAside</b><br/>On the player"]
    mode --> places["<b>ReturnPoints</b><br/>Shared with the staff mode"]
    guard["<b>BuildListener</b><br/>Teleports, commands, chests"] --> mode
    buildCommand --> zones["<b>MapZones</b><br/>Limits and state of each zone"]
    mapCommand["<b>MapCommand</b><br/>/map"] --> zones
    mapCommand --> updates["<b>MapUpdates</b><br/>Folder of the updates"]
    zones --> check["<b>ZoneCheck</b><br/>Differences and problems"]
    check --> landmarks["<b>Landmarks</b><br/>Given by each module"]
    updater["<b>MapUpdater</b><br/>At the start, before the players"] --> updates
    updater --> writer["<b>DifferenceWriter</b><br/>A few columns for each tick"]
    lock["<b>WorldLock</b><br/>Refuses WorldEdit and Axiom"] --> mode
```

`InventoryAside` writes the items with `ItemStack.serializeItemsAsBytes`. The loading of the chunks in the background exists in
`faction` (`SiteGround`), and moves to `common`. The states of a zone and the rules of the check do not depend on Paper, so they are
tested without a server.

### What was tried

Tried on 2026-12-24 on Paper 1.21.10, build 130, with WorldEdit 7.4.6 and a small test plugin, without Fireland, on a machine with 4 cores:

| Question | Result |
|---|---|
| Paste a whole zone of 256 by 256 blocks, full height, 25 million blocks | 59 s in one go. The game stops a server that does not answer for 60 s |
| Paste a whole zone of 128 by 128, 6.3 million blocks | 17 s |
| Write only the differences in the same zone, 179,000 blocks | **0.7 s**, and 45 to 95 ms for the slowest column of 16 by 16, so it can be spread over the ticks |
| Is the real map then the same as the file? | Yes: no block different when the writing ends, with the same biomes, and as many frames and displays. Some blocks then changed by themselves, probably water, because both worlds were running |
| Size of the file of this zone | 0.4 MB, for a natural terrain |
| Server killed in the middle of a paste | The next one ends with the right map |
| Inventory set aside, save, killed server, connection, `/build off` | The four objects are the same, with the name, the enchantment, the hidden data, the armor and the left hand |
| Can WorldEdit be refused to an operator in one world only? | Yes: 0 block in the real map, 1 in `build` |

Not tried, because it needs the game with the mod or the real server: Axiom itself, the links of PhatLoots, and the real map.

## Edge cases

| Case | What happens |
|---|---|
| **The mode** | |
| `/build` with a menu or a chest open | It closes first |
| The world `build` does not exist | `/build` is refused. A builder who was inside gets their inventory back, at the place where they entered |
| The place where they entered is now inside a new wall | The first free place above, or else the respawn point |
| The inventory set aside cannot be read | The mode does not end, the data stays on the player, and the log gives the cause. Nothing is erased |
| The permission is removed during the mode | The mode ends within a second |
| `/gamemode` or Axiom changes the game mode | Spectator and creative are allowed inside, survival and adventure are refused |
| An item of a vote arrives during the mode | It is with the creative inventory, so it is lost at the end. A message says it at the entrance |
| A builder dies in `build` | Refused, as in the staff mode |
| An item is thrown on the ground in `build` | It stays there |
| **The zones** | |
| Two zones that overlap | Refused at the creation, because the last one would erase the other |
| The limits change after the submission | The zone must be submitted again |
| The zone changes after the approval | The approved file does not change. Approving again replaces it |
| The zone is larger than the limit of `build.yml` | Refused, with the advice to cut it in two |
| `/map approve` while someone builds inside | Allowed: the copy is done in one tick for each column, and the reviewer is told that blocks moved during it |
| **The update** | |
| `/map publish` without an approved zone, or with a name already used | Refused |
| Server killed during the update | It starts again at the next start |
| A file is damaged | The update stops before the first block, the old map opens, and the log and the reviewers are told |
| An error in the middle, such as a full disk | The zones already changed go back to their saved state, and the old map opens |
| A player had disconnected in a place that is now a wall | At the connection, the first free place above, or else the respawn point |
| Items on the ground, or in a container that disappears | On the ground, they stay. The container is a problem found before the approval, and checked again at the start |
| The real map changed since the approval, during a maintenance | The update replaces it. `undo` gives it back |
| `/map undo` twice | Refused: only the last update can be undone |
| A landmark was moved between the approval and the restart | The check runs again at the start. A zone with a new problem is left out, and the reviewers are told |

## On the server

The pull requests of the code add these lines to [Upgrade to version 6](../../../docs/upgrade.md):

- copy the folder of the real map as the world `build`, without `playerdata`, `stats`, `advancements` and `uid.dat`, once the map
  of the opening is final;
- in `build`, no creature, no fire that spreads and no random growth, so the zone does not change without the builders;
- the permissions, the Axiom settings above, and the group of the builders;
- the list of the closed worlds, then `/map close` at the end of the maintenance.

To check there: the plugin of the NPCs and holograms, which may use armor stands or displays that an update must leave alone. The same
for the ones of the pets.

## Tests

Written before the code:

- **Mode:** each refusal, entering then leaving with a full inventory, unreadable data, a missing world, a permission removed.
- **Closed doors:** each teleport, command and ender chest that would let an item out of `build`.
- **Real map:** closed, open, open after a restart, and refused with a player connected.
- **States of a zone:** every allowed step, and every refused one.
- **Check:** each line of the table of the landmarks, with and without its problem.
- **Differences:** none, one block, a container of the same type with items, a frame with hidden data, the biomes.
- **Update:** two zones, a damaged file, an error in the middle, a second start, `undo`.

By the bots, on a real server: a builder enters, the server is killed before and after a save, and the inventory is the same. Then a zone is
created, approved and published, the server is killed during the update, and the real map must be the same as the file, with the loot
of a chest that did not change.

## Order of the work

One pull request for each step, after the names of the staff mode, which the first one uses.

1. The mode: inventory set aside, closed doors, world `build`, closed real map and maintenance.
2. The zones: creation, notes, line above the hotbar, submission, approval, and the check of the blocks.
3. The update: publication, differences at the start, and `undo`.
4. The landmarks of each module, the links of the loot chests, and the floating names.
5. The import of the builds made outside the game.

## Decisions of the review

Answered by Alexis on 2026-12-24:

- **License of Axiom:** the free access. The shop is not used any more, and the tokens are only won in the game.
- **Place of the builders:** the same server as the players.
- **Real map:** closed to everybody, except during a maintenance.
- **Announcement:** written by hand on Discord. Nothing in the game.
