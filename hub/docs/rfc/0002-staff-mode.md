# RFC 0002: the staff mode

- Status: draft
- Date: 2026-12-24

## Goal

`/mod` lets the staff watch the game without playing: nobody sees them, they see every name, they follow a player, read their inventory
and know if they are in combat. When it ends, the moderator is back where they were, with everything they had.

Left out:

- `/build`, which will have its own RFC;
- the sanctions: ban, mute, kick and freeze;
- changing the inventory of a player, see [question 2](#open-questions);
- the inventory of a player who is not connected.

The choices to make are in [Open questions](#open-questions). The rest of the document describes the recommended ones.

## In the game

### Entering and leaving

| Command | What it does |
|---|---|
| `/mod` | Enters the mode. Inside, opens the list of the players |
| `/mod <player>` | Goes to a player and watches them. Enters the mode first if needed |
| `/mod see <player>` | Opens the sheet of a player. Only inside the mode |
| `/mod off` | Leaves the mode |

One permission for all: `fireland.staff.mod`.

The moderator becomes a spectator: they fly, go through the walls, and nothing can touch them. They disappear for the players, also from the
list of the Tab key. A line above the hotbar reminds them that they are in the mode, and who they watch.

Entering is refused, with the reason:

| Situation | Why |
|---|---|
| In combat | It would be a way to flee |
| In a nest or in a bunker | Leaving this world ends the visit, so there would be no place to come back to |
| Dead, falling, under a parachute, or in a vehicle | It would cancel the fall |
| Waiting for a trip | The trip would move them during the mode |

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

- It shows copies, twice a second, so nothing can be taken or lost.
- **State:** health, hunger, thirst, infection, broken leg, stealth.
- **Combat:** the time left and the last attacker, or "not in combat".
- **Money:** pocket money, tokens, level and bounty.
- **Bank and backpack** open the views for the staff that exist already, with their own permissions.

## Design

### A spectator, with an inventory that never moves

The game already protects the inventory of a spectator: they cannot use, move, drop or pick up an item. So the mode does not take the
inventory away, it leaves it in place. There is no copy, so nothing to duplicate, and no moment where a crash finds it empty.

| | Spectator, inventory in place | Spectator, inventory set aside | Creative mode, with tools in the hotbar |
|---|---|---|---|
| Risk for the items | None is moved | A mistake in the code loses an inventory | The same, and the creative mode can create items |
| Walls | Goes through | Goes through | Blocked |
| Body | None | None | Can stop a bullet, press a plate, block the place of a block |
| Other modules | They already leave a spectator alone | The same | The same |
| Gestures | Clicks on a player, and menus | The same | One tool for each action |
| Item received during the mode, such as a vote | Arrives in the inventory | Must be merged at the end | Must be merged at the end |

The second one is still safe with the [crash rule](#crash-rule) if the items are written in the file of the player. `/build` will need
it, because its players use the creative mode. The mode of this RFC does not.

### Crash rule

Only three values are kept: the place, the game mode, and whether the player was flying. They are written in the persistent data of the
player, which the server saves in the same file as the inventory and the position. One file is always from one moment.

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
- No table and no immediate save, so the [rule of the saves](../../../CLAUDE.md#saving) does not change.

### Parts

The mode is the package `moderation` of `hub`, the only module that may read all the others.

```mermaid
flowchart TD
    command["<b>ModCommand</b><br/>/mod"] --> mode
    listener["<b>StaffModeListener</b><br/>Connection, clicks, damage"] --> mode
    listener --> sheet
    mode["<b>StaffMode</b><br/>Enters, leaves, who is inside"] --> rules["<b>EntryRules</b><br/>Why it is refused"]
    mode --> place["<b>ReturnPoint</b><br/>The place on the player"]
    mode --> hidden["<b>HiddenStaff</b><br/>Who sees whom"]
    command --> list["<b>PlayerListMenu</b>"]
    list --> sheet["<b>PlayerSheet</b>"]
    sheet --> reader["<b>PlayerReader</b><br/>Reads each module"]
    bar["<b>WatchBar</b><br/>Line above the hotbar"] --> reader
    names["<b>StaffNames</b><br/>Teams of the board of a moderator"] --> reader
```

`EntryRules` and the order of the list do not depend on Paper, so they are tested without a server.

### What the other modules change

| Module | Change |
|---|---|
| `survival` | Gives the time left and the last attacker of a combat, next to `isInCombat` |
| `survival` | The items used with a click (remedies, morphine, backpack, mask, lamp, parachute) ignore a click that was refused. Today they do not look at it |
| `progression` | The messages of arrival and departure only reach the players who can see the person |
| `common` | A command does not suggest a hidden player, and answers that they are not connected |
| `faction` | The menu of the members shows a hidden member as away |
| `hub` | The board of a moderator has its own teams: one for each player, always visible |

Nobody asks "is this a moderator?". They ask Paper if one player can see the other, as the mentions of the chat already do, so these
modules do not need to know `hub`.

### Hidden from whom

`HiddenStaff` hides a moderator from everyone except the other moderators who are in the mode. It is applied again when a player arrives.
The number of players in the list of the servers does not count them.

### Trace

Each entrance, with its length, each sheet and each player watched is a fact of the statistics, with the name of the moderator. It
answers a player who says that the staff used the mode to win.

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
| Can a spectator die? | Yes, with `/kill`, so the mode must refuse the damage |
| Is a hidden player in creative mode on the way of a shot? | An arrow goes through, a straight ray of the server stops on them |

## Edge cases

| Case | What happens |
|---|---|
| **Entering and leaving** | |
| `/mod` while a menu, a chest or a backpack is open | It closes first |
| `/mod off` outside the mode | A message says it |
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
| A moderator watches another one | Allowed, and only inside the mode |
| A moderator watches themselves | Refused |
| A backpack that was never opened | The message that exists already |
| **Connection** | |
| A moderator disconnects during the mode | No message of departure, because nobody knew that they were there |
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

- **Entry rules:** each refusal alone, and several at once.
- **Return point:** written then read, unreadable, with a missing world, and with a block at the place.
- **Hidden:** a player who arrives, two moderators, and one who leaves the mode while the other stays.
- **Clicks:** each item of the survival module in the hand, on air, on a block and on a player.
- **List and sheet:** the order, the pages, a player who leaves, and no button that gives an item.
- **Names:** a faction that hides its names, a combat that starts and ends, and the normal board after the mode.
- **Other modules:** arrival, departure, suggestions, and the menu of the members with a hidden player.

By the bots, on a real server: a full visit, then a killed server during the mode, before and after a save. The inventory, the money and
the place must be the same as before `/mod`.

## Order of the work

After the pull requests of the hub, because the names need its boards. One pull request for each step:

1. The mode: entering, leaving, hidden, refused actions, and the changes of the other modules. The bots play the crash.
2. The list, the sheet, and the combat of `survival`.
3. The names, the line above the hotbar, and the trace.

## Open questions

| N° | Question | Recommendation |
|---|---|---|
| 1 | Spectator with the inventory in place, spectator with the inventory set aside, or creative mode with tools? | Spectator with the inventory in place. It is saved because it never moves |
| 2 | Can a moderator take or change the items of a player? | No, only read. Taking an item from a cheater can come later, with its own permission |
| 3 | Where is the moderator after `/mod off`? | Always where they entered. Otherwise the mode is a free teleport for those who also play |
| 4 | Is `/mod` refused in combat, in a nest and in a bunker? | Yes, for the staff too |
| 5 | Who sees a moderator in the mode? | Only the others who are in the mode. A staff member who plays sees nothing |
| 6 | What happens after a disconnection? | The mode is over. Staying hidden from the connection needs another command |
| 7 | Do the players read a false "has left" message at the entrance? | No. The name only disappears from the list of the Tab key |
| 8 | Are the entrances, the sheets and the players watched recorded? | Yes, in the statistics, with the name of the moderator |
