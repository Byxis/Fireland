# RFC 0002: the staff mode

- Status: accepted
- Date: 2026-12-24

## Goal

`/mod` lets the staff watch the game without playing: nobody sees them, they see every name, they follow a player, read and change their
inventory, and know if they are in combat. When it ends, the moderator is back where they were, with everything they had.

The staff comes before the game: nothing refuses the mode to a moderator who plays.

Left out:

- `/build`, which will have its own RFC;
- changing what is in the bank or in a backpack: a moderator reads the first, and can take the second as a whole;
- the sanctions: ban, mute, kick and freeze.

The choices of Alexis are in [Decisions of the review](#decisions-of-the-review).

## In the game

### Entering and leaving

| Command | What it does |
|---|---|
| `/mod` | Enters the mode. Inside, opens the list of the players |
| `/mod <player>` | Goes to a player and watches them. Enters the mode first if needed |
| `/mod see <player>` | Opens the sheet of a player, connected or not. Only inside the mode |
| `/mod off` | Leaves the mode |

One permission for all: `fireland.staff.mod`.

The moderator becomes a spectator: they fly, go through the walls, and nothing can touch them. They disappear for the players, also from the
list of the Tab key, but not for the staff. A line above the hotbar reminds them that they are in the mode, and who they watch.

A moderator can enter at any moment. What they were doing ends properly first:

| Situation | What happens |
|---|---|
| In combat | The combat ends for them. The trace says that they were in combat |
| In a nest | They leave their group, without dying, and stay there to watch. The group goes on without them |
| In a bunker | They stay there. Their visit, and the one of their guests, ends when they leave this world |
| Falling, or under a parachute | The parachute closes. The place to come back to is the ground below |
| In a vehicle | They get off first |
| Waiting for a trip | The trip is cancelled |

After a nest or a bunker, `/mod off` brings them to where its normal exit leads, because the place inside may not exist any more.
Everywhere else, it brings them back to where they entered.

### Watching

| Gesture | Result |
|---|---|
| Left click on a player | Sees through their eyes. Sneaking stops it. It is the one of the game |
| Right click on a player | Opens their sheet |
| `/mod`, then a head | Left click goes to the player, right click opens their sheet |

While they watch a player, the line above the hotbar gives their health, the item in their hand, and their combat with the time left.

### Names

- Every name is visible, with the color and the name of the faction. The rule that hides them stays the same for everybody else.
- A player in combat has a `⚔` before their name, and their name is red.
- The game shows a name up to 64 blocks, and up to 32 blocks, never through a wall, for a player who sneaks.
- The key "Highlight Players (Spectators)" of the game shows the outline of every player through the walls. It has no key by default,
  so each moderator chooses one in the options of the game.

### List of the players

One head for each connected player, those in combat first, then by name. Under the name: faction, health, combat, and the kind of place
(safe zone, nest, bunker or outside). The last row has the pages and the button to leave the mode.

### Sheet of a player

| Part | Content |
|---|---|
| Rows 1 to 4 | The inventory, in the order of the game |
| Row 5 | The armor and the left hand |
| Row 6 | State, combat, money, bank, backpack, and the button to go to the player |

- It shows copies, read again twice a second. An item only moves with the clicks of the next part.
- **State:** health, hunger, thirst, infection, broken leg, stealth.
- **Combat:** the time left and the last attacker, or "not in combat".
- **Money:** pocket money, tokens, level and bounty.
- **Bank and backpack** open the views for the staff that exist already, with their own permissions.

### Sheet of a player who is not connected

`/mod see <player>` shows what the player had when they left: the inventory, the armor, the left hand, the health, the place, and the
date of the departure. The money, the bank and the backpack open as for a connected player. The title says that the player is away.

A moderator can also take and give items there, with the same clicks. The player finds the change at their next connection.

### Taking and giving an item

The sheet and the inventory of the moderator, under it, work like a chest: an item goes on the cursor, then to the chosen slot. A
right click takes a half or puts one, Shift and a click sends the stack to the other side, a double click gathers the same items, a
drag spreads them, and the keys of the hotbar swap.

- The armor only accepts a piece made for the slot.
- An item on the cursor belongs to nobody yet, and a save does not keep a cursor. So each save, and the end of the sheet, put it in the
  inventory of the moderator first. A crash undoes the two sides together.
- To remove an item from the game, the moderator takes it, and throws it away after the mode.
- The player is not told.
- Each move is in the [trace](#trace), with the item and the quantity.

## Design

### A spectator, with an inventory left in place

The game already protects the inventory of a spectator: they cannot use, move, drop or pick up an item. So the mode does not take the
inventory away, it leaves it in place. There is no copy, so nothing to duplicate, and no moment where a crash finds it empty. Only the
plugin can add or remove something, when the moderator [takes or gives an item](#taking-and-giving-an-item).

| | Spectator, inventory in place | Spectator, inventory set aside | Creative mode, with tools in the hotbar |
|---|---|---|---|
| Risk for the items | The mode moves none | A mistake in the code loses an inventory | The same, and the creative mode can create items |
| Walls | Goes through | Goes through | Blocked |
| Body | None | None | Can stop a bullet, press a plate, block the place of a block |
| Other modules | They already leave a spectator alone | The same | The same |
| Gestures | Clicks on a player, and menus | The same | One tool for each action |
| Item received during the mode, such as a vote | Arrives in the inventory | Must be merged at the end | Must be merged at the end |

The second one is still safe with the [crash rule](#crash-rule) if the items are written in the file of the player. `/build` will need
it, because its players use the creative mode. The mode of this RFC does not.

### Crash rule

Only three values are kept: the place to come back to, the game mode, and whether the player was flying. They are written in the persistent
data of the player, which the server saves in the same file as the inventory and the position. One file is always from one moment.

```mermaid
sequenceDiagram
    participant Staff as Moderator
    participant Mode as StaffMode
    participant File as File of the player

    Staff->>Mode: /mod
    Mode->>Mode: writes the place on the player
    Mode->>Staff: spectator, hidden
    Note over File: each complete save writes the player<br/>with this place
    alt /mod off
        Staff->>Mode: leaves
    else disconnection, stop or crash
        Staff->>Mode: connects again
    end
    Mode->>Staff: back to the place and to the game mode
    Mode->>Mode: removes the place
```

- A disconnection, a stop and a crash follow the same path: the next connection finds the place and ends the mode, before any other
  listener reads the player.
- A crash before the first save of the mode brings the player back to a moment when they had not entered it. Nothing is to repair.
- An item taken or given leaves one player and arrives at the other in the same tick, and both are saved together. A crash undoes the
  two sides or none.
- The mode needs no table and no immediate save, so the [rule of the saves](../../../CLAUDE.md#saving) does not change.

### Parts

The mode is the package `moderation` of `hub`, the only module that may read all the others.

```mermaid
flowchart TD
    command["<b>ModCommand</b><br/>/mod"] --> mode
    listener["<b>StaffModeListener</b><br/>Connection, clicks, damage"] --> mode
    listener --> sheet
    mode["<b>StaffMode</b><br/>Enters, leaves, who is inside"] --> before["<b>Interruption</b><br/>Ends the combat, the nest, the trip"]
    mode --> place["<b>ReturnPoint</b><br/>The place on the player"]
    mode --> hidden["<b>HiddenStaff</b><br/>Who sees whom"]
    command --> list["<b>PlayerListMenu</b>"]
    list --> sheet["<b>PlayerSheet</b>"]
    sheet --> reader["<b>PlayerReader</b><br/>Reads each module"]
    sheet --> transfer["<b>ItemTransfer</b><br/>Takes and gives"]
    sheet --> away["<b>AwayInventory</b><br/>Reads the file of a player"]
    transfer --> orders["<b>AwayChanges</b><br/>What waits for the player"]
    bar["<b>WatchBar</b><br/>Line above the hotbar"] --> reader
    names["<b>StaffNames</b><br/>Teams of the board of a moderator"] --> reader
```

The choice of the place to come back to and the order of the list do not depend on Paper, so they are tested without a server.

`ItemTransfer` compares the item of the inventory with the one on the screen at the moment of the click. If the player moved it in
between, nothing happens and the sheet is read again, so a click never takes another item.

### The inventory of a player who is not connected

The server already writes the inventory in the file of the player, `playerdata/<uuid>.dat` of the main world, when they leave. Paper has
no method to read it, so `AwayInventory` does:

1. It reads the file off the main thread, with `adventure-nbt`, a small library of the same authors as the texts of Paper.
2. It gives each item to `ItemStack.deserializeBytes`, with the version of the file. Paper then updates an item saved by an older version.
3. The sheet opens on the main thread. If the player came back in the meantime, it shows their real inventory.

A copy in the database was left out: it would only know the players who leave after the update, and it could differ from the file.

### Changing the inventory of a player who is not connected

The file of the player is never written by the plugin. The moderator gets the item at once, but the inventory of the moderator is only
saved later: with a file changed at once, a crash in between would lose the item. The server could also read the file at this moment,
because the player connects, and the item would be in both inventories.

So a change waits for the player, in the table `hub_away_items`: the player, the number of the slot, its item before, and its item after.

```mermaid
sequenceDiagram
    participant Staff as Moderator
    participant Changes as AwayChanges
    participant Save as Complete save
    participant Player as Player who comes back

    Staff->>Changes: takes the item of slot 12
    Changes->>Staff: the item, in the same tick
    Save->>Save: writes the moderator and the change together
    Player->>Changes: connects
    Changes->>Player: empties slot 12, before any other listener
    Changes->>Changes: forgets the change, in the same tick
    Save->>Save: writes the player and the change that is gone together
```

- The waiting changes are in memory, read when the server starts, and saved with the world like the rest. The sheet shows the file
  with them.
- Nobody else can touch the inventory of a player who is away, so the slot is still the same at the connection.
- **Crash before the save:** the moderator no longer has the item, and the change does not exist. Nothing happened.
- **Crash after the save:** the moderator has the item, and the change still waits.
- **Crash just after the connection of the player:** their file and the change both come back, and the next connection applies it again.

### What the other modules change

| Module | Change |
|---|---|
| `survival` | Gives the time left and the last attacker of a combat, next to `isInCombat`, and can end a combat |
| `survival` | Closes the parachute of a player on request |
| `nest` | Removes a player from their group without moving them, and gives where its exit leads |
| `faction` | Gives where the exit of the bunker leads |
| `survival` | The items used with a click (remedies, morphine, backpack, mask, lamp, parachute, bottle) ignore the click of a spectator. Today they accept it |
| `progression` | The messages of arrival and departure only reach the players who can see the person |
| `common` | `Travels` can cancel a trip |
| `common` | A command does not suggest a hidden player, and answers that they are not connected |
| `faction` | The menu of the members shows a hidden member as away, and the menus of the bounties and of the invitations leave them out |
| `hub` | The board of a moderator has its own teams: one for each player, always visible |

Nobody asks "is this a moderator?". They ask Paper if one player can see the other, as the mentions of the chat already do, so these
modules do not need to know `hub`.

### Hidden from whom

`HiddenStaff` hides a moderator from everyone who does not have `fireland.staff.mod`. It is applied again when a player arrives, and when
someone receives or loses this permission. The number of players in the list of the servers does not count the moderators in the mode.

The staff who plays sees them in the list of the Tab key, where the game writes the name of a spectator in grey italics, and in the
commands. Their body stays invisible in the world, because the game only draws a spectator for another spectator. In the mode, the
moderators see each other in the world too.

### Trace

Each entrance, with its length, each sheet, each player watched and each item moved is a fact of the statistics, with the name of the
moderator. It answers a player who says that the staff used the mode to win, and tells where a missing item went.

### What was tried

Tried on 2026-12-24 with two bots on Paper 1.21.10, build 130, and a small test plugin, without Fireland:

| Question | Result |
|---|---|
| Does a right click of a spectator on a player reach the plugin? | Yes |
| Do the buttons of a menu work for a spectator? | Yes. The click arrives already refused, and `MenuListener` accepts this |
| Can a spectator take an item from a menu, drop one, or change hands? | No |
| Does a right click in the air reach the plugin with the item in the hand? | Yes, so the mode must refuse it |
| Is the place still there after `save-all` and a killed server? | Yes, and the inventory too |
| Does a disconnection bring the player back to the place? | Yes, at the next connection |
| The watched player changes world | The moderator arrives with them, but no longer sees through their eyes |
| Can the inventory of a player who left be read from their file? | Yes, off the main thread. A sword with a name, an enchantment and hidden data, a stack, two pieces of armor and a shield were all the same as before the departure |
| Can a spectator die? | Yes, with `/kill`, so the mode must refuse the damage |
| Is a hidden player in creative mode on the way of a shot? | An arrow goes through, a straight ray of the server stops on them |

## Edge cases

| Case | What happens |
|---|---|
| **Entering and leaving** | |
| `/mod` while a menu, a chest or a backpack is open | It closes first |
| `/mod off` outside the mode | A message says it |
| `/mod` in combat, then a disconnection | They do not die, because their combat is over |
| The opponent of a moderator who enters | Their own combat ends after its normal time |
| `/mod` alone in a nest | The group has nobody left, so the nest ends as usual. The moderator stays until they leave |
| `/mod` while falling above the void or above water | The respawn point for the void, the surface for the water |
| The world of the place does not exist any more | The respawn point, with a message and a line in the log |
| A block was built at the place | The first free place above, or else the respawn point |
| The stored place cannot be read | The respawn point and the survival mode. The inventory did not move, so nothing is lost |
| The permission is removed during the mode | The mode ends within a second |
| `/gamemode` or another plugin changes the game mode | Refused. `/mod off` comes first |
| The console types `/mod` | Refused, with the reason |
| **During the mode** | |
| `/kill`, or the void | Refused: a moderator in the mode cannot die |
| A right click with a remedy, a backpack or a weapon in the hand | Nothing is used. The shots are refused with the event of WeaponMechanics |
| A right click on a chest, a door, a shop or a steward | Nothing opens |
| An item is given by a vote or by `/give` | It arrives in the inventory. If it is full, the item falls where the moderator is, as for any player |
| Thirst, infection, broken leg, effects | The modules leave a spectator alone, so they wait. The time of an effect of the game goes on |
| Capture of a zone | A spectator does not count |
| A moderator writes in the chat | The message is sent as usual, so it reveals that they are connected |
| A moderator enters a bunker with `/bunker join` | Allowed. `/mod off` still brings them back to the first place |
| **Watching** | |
| The watched player disconnects | The moderator stays there, and a message says it |
| The watched player dies | The moderator stays there, and watches again with a click |
| The watched player changes world | The mode watches them again after the arrival |
| The sheet is open when its player leaves | It closes, with a message |
| A moderator watches another one | Allowed |
| A moderator watches themselves | Refused |
| A backpack that was never opened | The message that exists already |
| **Taking and giving** | |
| The player moved, used or dropped the item before the click | Nothing is taken, and the sheet shows the new content |
| The inventory of the one who receives is full | Refused. If only a part fits, only this part moves |
| The player has the item on the cursor of their mouse | It is not in the sheet until they put it down |
| The player has a chest or a menu open | It works, because only their inventory changes |
| The player has their backpack open, and it is taken | It closes first, so its content stays with it |
| The player dies or leaves at the same moment | The sheet closes, and nothing moves |
| The player reports a missing item | The trace tells the staff who took it |
| Two moderators click on the same item | The first one takes it, the second one reads the sheet again, also for a player who is away |
| A piece of armor is given | It goes in the inventory, never on the body |
| **Player who is not connected** | |
| The name is unknown | A message says it |
| The player has no file, or it cannot be read | A message says it, with a line in the log for the second one. The rest of the sheet still opens |
| One item cannot be read | It is replaced by a barrier, and the others are shown |
| The player connects while the sheet is open | The changes already made are applied, then the sheet closes with a message. The next one is the live one |
| The moderator clicks while the player is connecting | The change waits like the others, and is applied when the player enters the world |
| The same slot is changed twice | One change is kept, from the first item to the last one |
| An item is taken, then given back | The change disappears if the slot is as before |
| A slot is not the expected one at the connection, for example after an old file was put back by hand | This change is not applied, and the log gives the item, the player and the slot |
| The player never comes back | The change waits, without any effect |
| The player left in the mode | Their inventory never moved, so it is complete |
| The server stopped without a save | The file is the one of the last save, like the rest of the game |
| **Connection** | |
| A moderator disconnects during the mode | Only the staff reads the message of departure, because the players did not know that they were there |
| They come back | Normal arrival, visible, at their place, outside the mode |
| A planned restart | The same as a disconnection |
| A player arrives while a moderator is in the mode | They never see them |

## On the server

The pull request of the code adds these lines to [Upgrade to version 6](../../../docs/upgrade.md):

- give `fireland.staff.mod` to the staff;
- the locator bar must be off (`/gamerule locatorBar false`), as for the stealth;
- if the staff has `essentials.vanish` or `essentials.invsee`, decide if they keep them: `/mod` replaces both, and the second one can
  change an inventory without a trace.

To check there, because a test server does not have these plugins: `/list`, `/msg` and `/seen` of EssentialsX must not reveal a hidden
moderator, a weapon in the hand must not shoot, and the loot chests must not open.

## Tests

Written before the code:

- **Entering:** each situation of the table alone, and several at once, such as a combat during a fall.
- **Return point:** written then read, unreadable, with a missing world, and with a block at the place.
- **Hidden:** a player who arrives, a staff member who plays, and a permission given or removed during the mode.
- **Clicks:** each item of the survival module in the hand, on air, on a block and on a player.
- **List and sheet:** the order, the pages, and a player who leaves.
- **Items:** a stack, one item, a full inventory, a part that fits, an item that moved, a backpack that is open. The total of both
  inventories never changes.
- **Player who is not connected:** the armor, the left hand, an unknown item, a file that is missing or broken, and a player who comes back
  during the reading.
- **Changes that wait:** one taken, one given, two on the same slot, one undone, a connection with the sheet open, and a slot that is not
  the expected one.
- **Names:** a faction that hides its names, a combat that starts and ends, and the normal board after the mode.
- **Other modules:** arrival, departure, suggestions, and the menu of the members with a hidden player.

By the bots, on a real server: a full visit, then a killed server during the mode, before and after a save. The inventory, the money and
the place must be the same as before `/mod`. Then a server killed after an item was taken: it must be in one inventory, never in two
or in none. The same with a player who is away, killed before the save, after it, and just after the player comes back.

## Order of the work

One pull request for each step. The first one does not need the others of the hub. The next ones come after them, because the names use the
boards of the sidebar.

1. What the players see of a hidden player, and the clicks of a spectator, in the other modules.
2. The mode: entering, leaving, hidden, refused actions, and what ends at the entrance. The bots play the crash.
3. The list, the sheet, and the sheet of a player who is not connected.
4. Taking and giving an item, to a connected player, then to one who is away.
5. The names, the line above the hotbar, and the trace.

## Decisions of the review

Answered by Alexis on 2026-12-24:

- **The items of a player:** a moderator can take and change them.
- **Combat, nest and bunker:** the mode is never refused, because the staff is more important than playing.
- **Who sees a moderator in the mode:** all the staff sees all the staff, in the mode or not.
- **The inventory of the moderator:** it stays in place, and the moderator is a spectator.
- **After `/mod off`:** the moderator is where they entered, or at the exit of the nest or of the bunker.
- **After a disconnection:** the mode is over.
- **Entering:** the players do not read a false "has left" message.
- **Trace:** the entrances, the sheets, the players watched and the items moved are in the statistics, with the name of the moderator.
- **An item taken or given:** the player is not told.
- **A player who is not connected:** the staff can see their inventory, and take or give items there too.
