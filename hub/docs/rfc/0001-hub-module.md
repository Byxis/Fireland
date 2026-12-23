# RFC 0001: the hub module

- Status: draft, accepted when its pull request is merged
- Date: 2026-12-23

## Goal

Give one owner to what touches every module at once, and to what belongs to none of them:

- the windows of the first connection and the choice of the language;
- the main menu, opened by the steward (intendant);
- the sidebar and the names above the heads;
- the mentions in the chat;
- the planned restart;
- the commands of the staff, and the facts sent to the statistics.

With it, only the class that starts and links the modules stays in `src`, as decided in the
[RFC of world](../../../world/docs/rfc/0001-world-module.md#what-remains-in-src).

Left out, for a later version: the new design of the sidebar and the status icons (6.3.0), the achievements (6.5.0), the names
visible at less than 4 blocks, and custom textures for the menu.

The choices that Alexis still has to make are in [Open questions](#open-questions). Each one has a proposal, and the rest of this
document is written as if the proposals were accepted.

## Borders

`hub` may use all the other modules, and none of them uses it. `Fireland` starts it last. The RFCs of `faction` and `nest` were written
before this module: where they give the main menu, the sidebar, the name tags or the statistics to `plugin`, it is now `hub`.

| Subject | Who decides | What `hub` does |
|---|---|---|
| Content of a menu of factions, bounties, nests, quests, levels, boosters | Its own module | Opens it, and gives the way back |
| Color of a faction, and the perk that shows the names | `faction` | Puts it above the heads |
| Prefix of the faction in the chat | `faction` | Nothing |
| Format of a chat line | The chat plugin of the server | Only changes the mentions |
| Tutorial and compass of the first join | `world` | Nothing. The windows come before the player enters the world |
| Death when leaving in combat or in a nest | `survival`, `nest` | Kicks the players, which these modules do not count as leaving |
| Night vision of the goggles | `survival`, which removes only the effect that it gave | Gives the one of the staff |

## First connection

Three windows, before the player enters the world:

```mermaid
flowchart TD
    login["The player connects"] --> blocked{"Blocked for their age?"}
    blocked -- yes --> discord["Refused, with the link of the Discord"]
    blocked -- no --> language{"Language chosen?"}
    language -- no --> choose["Window 1: language"] --> rules
    language -- yes --> rules{"Current rules accepted?"}
    rules -- no --> read["Window 2: rules"]
    read -- refuses --> bye["Disconnected, can come back"]
    read -- accepts --> age
    rules -- yes --> age{"Age confirmed?"}
    age -- no --> ask["Window 3: at least 16?"]
    ask -- no --> block["Blocked"] --> discord
    ask -- yes --> world["Enters the world"]
    age -- yes --> world
```

- **Everyone sees them**, also the players of the earlier versions and the staff.
- **Each answer is written at once.** A player who leaves in the middle starts again at the missing question.
- **The Escape key does nothing.** Only a button answers.
- **The player has 8 minutes in all.** Then they are disconnected, with a message that says to come back. The limit has to stay under
  10 minutes, because `core` forgets the data of a player who takes longer to enter.
- **Age:** the button says "I am 16 or older". Only the answer and its date are kept, never an age or a date of birth.
- **A player under 16** reads a second window that says what will happen, with a button to go back. If they confirm, they are blocked
  until the staff unblocks them, and the message gives the link of the Discord.

### Rules

The text is in `rules_fr.yml` and `rules_en.yml`. It comes from the rules of the Discord, adapted to the game:

| N° | French | English |
|---|---|---|
| 1 | Restez respectueux : pas d'insultes, de harcèlement, de flood ni de divulgation d'informations personnelles. | Be respectful: no insults, harassment, flooding or sharing of personal information. |
| 2 | Aucune remarque raciste, homophobe ou contre une religion n'est tolérée. | Racist or homophobic remarks, and remarks against a religion, are not tolerated. |
| 3 | Pas de sujets politiques. On est là pour jouer. | No politics. We are here to play. |
| 4 | Pas de publicité sans l'accord d'un administrateur. | No advertising without the agreement of an administrator. |
| 5 | Un lien pornographique, gore ou choquant entraîne un bannissement direct. | A pornographic, gory or shocking link means an immediate ban. |
| 6 | Le TP-kill, les arnaques et l'exploitation de bugs sont interdits. Signalez les bugs sur le Discord. | TP-killing, scams and bug abuse are forbidden. Report bugs on the Discord. |
| 7 | La triche est interdite : clients modifiés, X-ray, macros, et mods qui donnent un avantage, comme une minimap ou un fullbright. | Cheating is forbidden: modified clients, X-ray, macros, and mods that give an advantage, such as a minimap or fullbright. |
| 8 | L'AFK farm est interdit. | AFK farming is forbidden. |
| 9 | Le staff est là pour aider, pas pour servir. Respectez-le. Pour tout problème, passez par le support du Discord. | The staff is here to help, not to serve. Respect them. For any problem, use the support on the Discord. |
| 10 | N'insistez pas auprès des administrateurs ou des joueurs après un refus. | Do not keep pressing administrators or players after a refusal. |
| 11 | Les remboursements se font uniquement avec une preuve. | Refunds are only made with proof. |
| 12 | Les règles sont les mêmes pour tous. Acheter un grade ne protège pas d'un bannissement. | The rules are the same for everyone. Buying a rank does not protect you from a ban. |
| 13 | Le serveur est en bêta : des bugs et des pertes peuvent arriver, et l'équipe ne peut pas en être tenue responsable. | The server is in beta: bugs and losses can happen, and the team cannot be held responsible for them. |

The rules that only concern the Discord stay there: the wrong channels, the pings and private messages to the administrators, the private
channels, the YouTuber rank and the name to use. The age of 16 has its own window.

`hub.yml` holds the version of the rules, a whole number. When the staff raises it, everyone sees the rules again at their next
connection. A corrected typing mistake does not need a new version. `/rules` shows the text again at any time.

### Language

- The first window is written in both languages, and the language of the game comes first.
- `/language fr`, `/language en` and `/language auto` change it later. `auto` follows the language of the game again.
- It changes the messages, the menus, the sidebar and the windows, at once.
- It does not change the names of the items, because the resource pack translates them, and the pack follows the language of the game.
  The window says it.

`Messages` reads the language of the game today. `core` receives a small class, `Languages`, which knows the choice of the connected
players and gives the one of the game otherwise. `Messages` and the texts of the quests ask it. `hub` stores the choices.

## Main menu

The NPC of the steward opens it: the console types `hub open <player>`. Players have no command for it, the staff has `/hub`.

| Button | Opens | Module |
|---|---|---|
| Daily quests | `QuestMenu` | `progression` |
| Boosters | `BoosterMenu` | `economy` |
| Your level, with the banner of the nation | `LevelMenu` | `progression` |
| Auctions | The menu of CrazyAuctions | The other plugin |
| Essaims | `CalendarMenu` | `nest` |
| Bounties | `BountyMenu` | `faction` |
| Factions | `FactionMenu` | `faction` |

- Every menu of Fireland has a button that comes back here. `core` already gives it.
- A player who can choose a nation first sees that choice, as today. A new button, "Later", opens the main menu, so a player who wants
  to stay neutral is no longer stopped.
- The button of the factions tells a player without a faction how to create or join one.
- The auctions open with `/ah`. The player holds the permission `crazyauctions.access` only while this command runs, from Paper and
  never from LuckPerms. It is what happens today, and it keeps `/ah` closed elsewhere.
- The button of the achievements disappears until they exist.

## Sidebar

| Line | Content |
|---|---|
| Money | The pocket money, rounded down, and the tokens |
| Bank | The money of the bank, rounded down |
| State | Infection with its name, thirsty, hungry (6 food points or less), or healthy |
| Stealth | The score without decimals, in the color of its cause, and "(Recherché)" with a bounty |
| Level | The rank in the nation, and the level |

- It is read again twice a second, as today, but only a line that changed is sent. The numbers on the right disappear.
- `/sidebar` hides it or shows it. The choice is kept.
- Each player has one board from the connection to the departure. Today, a new one is made twice a second.
- A value that cannot be read shows `?`, never 0.

## Names above the heads

- Every name is hidden, except between the members of a faction that bought the perk. They see the names in the color of the faction.
- The players do not push each other.
- The teams are named after the number of the faction, so a new name or a faction called `server` changes nothing.
- A change is seen at once: member who comes or leaves, perk bought, new color, faction disbanded.

The boards are one for each player, so each one holds all the teams. `NameTags` calculates them once and applies the difference to
every board.

## Chat

- `@name` warns this player: their name is in color, and they hear a note.
- The name alone does the same, and is shown as `@name`.
- It must be the whole name: `Bobby` does not warn `Bob`. With `@`, capitals do not matter. Without it, they must be the same as in the
  name, as today, so an ordinary word warns fewer players by accident.
- `@everyone` warns everyone, with the permission `fireland.chat.everyone`. Without it, it is only a word.
- Only the players who receive the message are warned. One message gives one note at most to each.

## Restart

- `/frestart <minutes>` plans a restart, from 1 to 1,440 minutes. `/frestart stop` cancels it.
- A bar shows the time left. It is green, then red for the last 15 seconds.
- A message comes at the beginning, then at 10 minutes, 5 minutes, 1 minute and 15 seconds. These moments are in `hub.yml`.
- At the end, nobody can enter any more, the players are disconnected with a message, and the server restarts. The 15 seconds of wait
  disappear: `Sessions` already waits for the end of the saves when the server stops.
- Nobody dies because of a planned restart, neither in combat nor in a nest. A group in a nest is lost, as decided in its RFC.

The plugin calls the restart of the server directly. Without a `restart-script` in `spigot.yml`, the server only stops, and what hosts it
must start it again. This has to be checked on the production server, with a line in `docs/upgrade.md`.

## Commands of the staff

| Command | Permission | What it does |
|---|---|---|
| `/n`, `/nv`, `/nightvision` | `fireland.staff.vision` | Turns the night vision on or off, without a time limit |
| `/speedfly <0.1 to 10>`, `/fs` | `fireland.staff.fly` | Changes the speed of the flight. Without a number, back to the normal speed, 1 |
| `/rename <name>` | `fireland.staff.rename` | Renames the item in the hand, with the colors `&`. Without a name, gives back the original one |
| `/stack` | `fireland.staff.stack` | Groups the same items of the inventory |
| Elytra | `fireland.staff.boost` | Gliding with an empty hand accelerates, and more when sneaking |

- The other short names of today stay: `/sf`, `/flyspeed`, `/nightv`, `/vision` and `/vis`.
- `/rename` changes only what is displayed. The game recognizes an item by its identifier, so it still works.
- `/stack` never goes above the size of a stack of the item: 4 for the medicines, 32 for the ammunition. It leaves the armor and the
  left hand alone. The two permissions of WorldGuard that it used are no longer read.

## All commands

| Command | Permission | Who |
|---|---|---|
| `/hub`, `/intendant` | `fireland.hub.open` | Staff |
| `/hub open <player>` | `fireland.hub.open` | The console, for the NPC |
| `/language <fr, en or auto>` | `fireland.language.choose` | Players |
| `/rules` | `fireland.rules.read` | Players |
| `/age unblock <player>` | `fireland.age.manage` | Staff. The player answers the question again |
| `/sidebar` | `fireland.sidebar.toggle` | Players |
| `/discord` | None | Players |
| `/frestart`, `/frs`, `/rs` | `fireland.restart.manage` | Staff |
| The ones of the staff | Above | Staff |

The alias `/restart` disappears, because it is already the name of a command of the server.

## Design

### Parts

Each part is a package. They do not call each other, except `nametag`, which uses the boards of `sidebar`.

| Package | Content |
|---|---|
| `welcome` | The three windows, the rules, the age, the language |
| `menu` | The main menu |
| `sidebar` | The boards of the players and their lines |
| `nametag` | The teams |
| `chat` | The mentions |
| `restart` | The countdown and its bar |
| `staff` | The commands of the staff and the elytra |
| `statistics` | One listener for each module, which turns its events into facts for `analytics` |

### Rules without Paper

`Admission` receives the answers already given and the version of the rules, and says which window comes next. `Countdown` receives the
clock and says what to announce. `Mentions` receives a text and some names, and gives the places to color. `StackMerger` receives
quantities. All of them are tested without a server, like the rules of
[survival](../../../survival/docs/adr/0001-rules-apart-from-the-game.md).

### The windows and the connection

Paper sends `AsyncPlayerConnectionConfigureEvent` outside the main thread, before the player enters the world. The listener shows a window
and waits for the answer there. Nothing else waits: neither the game nor the other players.

```mermaid
sequenceDiagram
    participant Player
    participant Paper
    participant Core as SessionListener of core
    participant Welcome as WelcomeListener
    participant Database

    Player->>Paper: connects
    Paper->>Core: AsyncPlayerPreLoginEvent
    Core->>Database: loads the player
    Paper->>Welcome: AsyncPlayerConnectionConfigureEvent
    Welcome->>Database: reads the answers
    loop each missing answer
        Welcome->>Player: shows the window
        Player->>Welcome: answers
        Welcome->>Database: writes it
    end
    Welcome-->>Paper: done
    Paper->>Player: enters the world
```

### Files

| File | Content |
|---|---|
| `hub.yml` | Version of the rules, minimum age, time to answer, moments announced before a restart |
| `rules_fr.yml`, `rules_en.yml` | The rules |

A mistake or a missing file stops the start, with the name of the file. Nobody can accept rules that they cannot read.

### Table

`hub_players`: player, language chosen, version of the rules accepted and its date, answer about the age and its date, sidebar hidden.

It is written at once, not with the world: nothing in it can be lost or duplicated with an item. Nothing is copied from version 5.

### On the server

The pull requests of the code add these steps to [Upgrade to version 6](../../../docs/upgrade.md):

| Before | Now |
|---|---|
| `fireland.command.intendant`, `fireland.admin.intendant` | `fireland.hub.open` |
| `fireland.command.n` | `fireland.staff.vision` |
| `fireland.command.flyspeed` | `fireland.staff.fly` |
| `fireland.command.Rename` | `fireland.staff.rename` |
| `fireland.command.stack` | `fireland.staff.stack` |
| `fireland.chat.admin` | `fireland.chat.everyone` |
| Operator, for `/frestart` | `fireland.restart.manage` |
| Two names in the code, for the elytra | `fireland.staff.boost` |

- The NPC of the steward runs `hub open %name` as the console.

## Edge cases

| Case | What happens |
|---|---|
| **First connection** | |
| The rules are refused | Disconnected with a message. The next connection asks again |
| The connection drops during a window | The answers already given are kept |
| An answer cannot be written, or the answers cannot be read | Disconnected with the message of `core`. Nobody enters without a recorded answer |
| The rules change while players are connected | They keep playing, and read them at their next connection |
| The version of the rules goes down in the file | Nothing is asked again |
| A blocked player tries again | Refused before any window |
| `/age unblock` on a player who is not blocked, or unknown | A clear message |
| The game is in German | The window proposes English first, and `auto` shows English |
| `/language` with a menu open | The next menu is in the new language |
| **Main menu** | |
| `/hub open` on a player who is not connected | The console reads it |
| CrazyAuctions is not installed | The button is not shown, and the log says it once |
| Two clicks on a button | The menu opened first replaces this one, so the second click does nothing |
| **Sidebar and names** | |
| Infected, thirsty and hungry | The three are shown |
| The sidebar is hidden | The names above the heads still follow their rules |
| A player leaves their faction while away | Their name is hidden when they come back |
| A faction without a color | White |
| **Chat** | |
| A player mentions themselves | In color, without a note |
| The message is cancelled, for example by a mute | Nobody is warned |
| The player mentioned ignores the author, or is hidden from them | No note. A hidden player's name stays a word, so nobody learns that they are here |
| Two names are mentioned, or the same one twice | Each player hears one note |
| `@Bob,` or `(@Bob)` | Recognized |
| **Restart** | |
| A second restart is planned | It replaces the first one, and it is announced |
| `/frestart stop` without a planned restart | Only the author is told |
| `/frestart stop` during the last second | Accepted until the players are disconnected, then refused |
| A player connects during the countdown | They see the bar |
| A moment to announce is longer than the countdown | It is skipped |
| French and English players are connected | One bar for each language |
| The server stops before the end | The plan is forgotten |
| **Staff** | |
| `/speedfly` without the right to fly | Refused, with the reason |
| `/speedfly` with a text, 0, or a negative number | Refused |
| `/rename` with an empty hand | Refused |
| `/stack` when there is nothing to group | A message says it |
| Milk or a death removes the night vision | `/n` gives it back |
| The console types a command that needs a body | Refused, with the reason |

## Bugs of version 5

Found by reading the code. None was tried in the game.

| Bug | Cause | In version 6 |
|---|---|---|
| **Main menu** | | |
| The achievements button does nothing | It was never written | Removed until they exist |
| A player who can choose a nation never reaches the menu | The choice always opens in its place | A button "Later" |
| A staff member needs two permissions for `/intendant` | `plugin.yml` and the code do not ask for the same one | One |
| A menu of another plugin can be taken for ours | It is recognized by a word of its title, such as "Zones" | Recognized by its object |
| Each click on the auctions leaves an object on the player until they disconnect | The temporary permission is emptied, never removed | Removed after the command |
| **Sidebar and names** | | |
| Every player receives a new board twice a second | It is made again even if nothing changed | One board, only the changes |
| The players still push each other | The rule is not copied to the board of each player | It is |
| 99.60 $ is shown as 100 $ | The money is rounded to the nearest | Rounded down |
| A new color is not seen above the heads until a restart | Nothing tells the name tags | The events of `faction` |
| **Chat** | | |
| "Bob" is warned when someone writes "Bobby" | The name is searched anywhere | Whole name only |
| An administrator who writes "everyone" in a sentence warns the whole server | The word alone is enough | Only `@everyone` |
| A muted player can still warn the others | A cancelled message is read too | Ignored |
| The rest of the line loses its color after a mention | The colors are reset | Only the name changes |
| **Restart** | | |
| `/frestart` alone breaks the command | The missing word is read anyway | A message |
| `/frestart 10 20` announces a mistake, then plans the restart | The command goes on after the message | Refused |
| A negative number announces a restart that never comes | It is not checked | Refused |
| `/frestart stop` during the last 15 seconds says "cancelled", then the server restarts | The restart is already started, and nothing stops it | Refused, with the reason |
| `/frestart stop` tells everyone that a restart is cancelled when none was planned | It is not checked | Only the author is told |
| The bar stays red for the next restart | The green color is never put back | It is |
| The players in combat die | A kick counts as leaving | `survival` looks at the reason |
| **Staff** | | |
| `/speedfly` alone, with a text, or under -10 breaks the command | The number is not checked | Refused |
| `/speedfly` says nothing to a player who cannot fly | No message | The reason |
| `/rename` says "renamed" with an empty hand | It is not checked | Refused |
| `/stack` always says that the items are grouped | It is not checked | The real result |
| `/stack` can make stacks above the size of the item | A permission of WorldGuard allows it | Never |
| The elytra boost stops after a new connection, until a restart | The old player object is kept | The permission is checked in flight |
| Some texts are in English only, the others in French only | They are written in the code | Both languages |

## Tests

Written before the code:

- **Admission:** each window with each answer missing, an older and a newer version of the rules, a blocked player, and the time limit.
- **Languages:** a choice, `auto`, and a game that is neither French nor English.
- **Mentions:** a name with and without `@`, a name inside another one, capitals in both cases, punctuation, the author, `@everyone` with and without the permission.
- **Countdown:** each announcement once, a short countdown, a replacement, and a cancellation at each moment.
- **Sidebar:** each state alone and together, 99.60 $, an unknown value, and no message when nothing changed.
- **Name tags:** each event of `faction`, and two factions whose names differ only by capitals.
- **Stacks:** stacks of 4, full, partly full, and items that differ only by their identifier.
- **Files:** each kind of mistake, and the shipped files are valid.
- **Storage:** on a real MariaDB, what is read is what was written.

What only a real server can show: a long wait in the windows without a disconnection by the game, the chat plugin with the mentions,
the names above the heads and the collisions, the NPC, the auctions, the restart, and that `/stack` is the one of Fireland and not of
WorldGuard.

## Order of the work

One pull request for each step. The first two only need what is already merged.

1. The module, the restart, the chat and the commands of the staff.
2. `Languages` in `core`, then the windows of the first connection.
3. The sidebar. The infection, the stealth and the bounties are given by functions of `src` until their modules exist.
4. The name tags, after the factions.
5. The main menu, after the factions and the nests, and the statistics of each module as it arrives.

## Decisions of the review

Answered by Alexis on 2026-12-23:

- **The rules:** the ones of the Discord, adapted to the game. The text is in [Rules](#rules).
- **Cheating:** it has its own rule, which also names the mods such as a minimap or fullbright.
- **Mentions:** a name without `@` still warns the player, and is replaced by `@name`.

## Open questions

Each proposal is what the document describes, and the code can start with it.

1. **A player who clicks "under 16" by mistake.** Proposed: a second window warns them before the block, with a button to go back.
2. **The language of the items.** `/language` cannot change it. Proposed: keep `/language`, and say it in the window.
3. **The nation at the first visit.** Proposed: a button "Later" opens the main menu, and the choice comes back at the next visit.
4. **The button of the achievements.** Proposed: hidden until version 6.5.0.
5. **The auctions.** Proposed: only through the steward, as today. The other choice is `/ah` everywhere for everyone.
6. **`/stack`.** Proposed: for the staff, and never above the size of a stack.
7. **The announcements of a restart.** Proposed: 10 minutes, 5 minutes, 1 minute and 15 seconds.
