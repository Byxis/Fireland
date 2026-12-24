# RFC 0001: the nest module

- Status: accepted
- Date: 2026-12-23

## Goal

A nest is a dungeon for one to four players: waves of monsters, doors that open, a boss and a reward. This module holds
everything that happens there, with the rules already decided in the features document, and without the bugs of version 5.

"Nest" is the name in the code. The French game keeps "essaim", and so do the names of the nests, such as `crypte`.

Left out, for a later version:

- **Version 6.2:** several groups at the same time in one nest, going on after a crash, and starting kits for the beta tests.
- **Version 6.6 and 6.7:** the revival made by Fireland, and the puzzles that open a door.
- The rooms, the bosses and the balance of the monsters. They belong to the map and to MythicMobs.

## Borders

| Subject | Who decides |
|---|---|
| Groups, invitations, expeditions, waves, keys, rewards of a nest | `nest` |
| A player who reconnects inside the world of the nests | `nest`, which receives the respawn point as a function |
| Five seconds of protection after leaving a nest | `nest`, with the `Protections` of `common` that every module shares |
| Factions and their members | `faction`. `nest` receives `membersOf` as a function, and `faction` never knows a nest |
| Safe zones, respawn point, night titles | `world`. The two modules do not know each other |
| Is the blood moon up? | `world`. `nest` receives the answer as a function |
| Countdown of ten seconds without moving | `common`, class `Travel`, written by the first module that needs it |
| No broken leg and no parachute in a nest | `survival`, which receives "is this player in a nest?" as a function |
| The menu of the steward | `plugin`. Its button opens the calendar of this module |

The functions are linked by the `plugin` module, like the infection given to `progression`.

## The rules

### Entering

1. A player right clicks the frame in front of the nest. They need a faction, the permission of this nest, and its conditions: a
   level or an item. A player in combat is refused, an infected one is not.
2. They wait ten seconds without moving, then arrive in the hall as the leader of a new group.
3. The leader invites connected members of the faction. Each one clicks the same frame in front of the nest, checks the same
   rules, and also waits ten seconds.
4. The leader chooses a difficulty, and the expedition starts. A group that has not started after 15 minutes is brought back to
   the entrance.

One group at a time uses a nest. After a success, a player waits one hour before entering the same nest again.

### Difficulties

| | Échappatoire | Étreinte Mortelle | Lune de Sang |
|---|---|---|---|
| Inventory at death | Kept | Lost | Lost |
| Revival by a friend | Allowed | Impossible | Impossible |
| Content of the PhatLoots chests | Normal | Better | The best |
| Tokens | Normal | Normal | 5 more |
| Points of chance added to the chests | 0 | 2 | 4 |
| When | Always | Always | Only during a blood moon |
| Leaving during the expedition | Allowed, without reward | Refused | Refused |

The revival is a permission of ReviveMe. The module takes it away from the group during the expedition only, in memory, so a
crash can never leave a player without it.

Lune de Sang can only be started while the blood moon is up: one night out of eight, about nine minutes every two hours and
forty minutes. The menu says so the rest of the time, and an expedition that has started continues after sunrise. The group can
wait for the moon in the hall, within its 15 minutes.

An expedition lasts two hours at most. The group is warned, then brought to the entrance without reward.

### Waves

A wave is a group of monsters of the same kind. A command block of the map starts it, and the module reports its end.

- **Number of monsters:** 80 % of the number in the file for one player, 120 % for two, 160 % for three and 200 % for four. The
  group is counted when the wave starts, and only for the waves that ask for it.
- **Rhythm:** a first delay, then a delay between monsters. A factor can make it faster or slower after each monster. At 0.9,
  each delay is 10 % shorter than the one before.
- **End:** when no monster is left to appear or to kill, the actions of the wave run in order. An action is a command or a
  pause.
- **Stop:** the end, the failure, a reset, or a command of the staff stops the wave. Nothing appears afterwards, and its
  monsters are removed.

### Signals of the map

The doors and the decor are made of command blocks. The module speaks to them by placing a block of redstone at a position of
the file: `reset`, `solo`, `difficulty` 1 to 3, then `start`, in this order, as today. The map does not change for version 6.

### Keys

A key opens a side room of its nest during the expedition, and also after the boss. It breaks when it opens the door. The map
closes the door again when the nest is reset, as today.

### End

1. The map runs `/essaim finish <nest>` when the boss dies. The members still alive receive the reward.
2. They have eight minutes to open the chests, with a reminder each minute, then they are brought to the entrance.
3. A side mission can stop this countdown with `/essaim unfinish <nest>`. The next `finish` starts eight new minutes, without a
   second reward.
4. The nest is reset as soon as it is empty, whatever the reason.

### Rewards

| Reward | How often |
|---|---|
| Tokens | Once every seven days for each nest |
| Trophy, an item of the catalog | The same |
| Experience | The same |
| Pet, a permission | Once |
| PhatLoots chests | Each time |

A nest can be played again after one hour without limit. Only the chests then give something.

### Opening

A nest is always open by default. Its file can list days, such as only Sunday, in Paris time. It can also change the hour of
waiting, for example to 180 days. Together, these two settings replace the "event" nests of version 5, which no nest of the
repository uses.

A group that is already inside when the day ends can finish.

## Design

### Classes

| Class | Role |
|---|---|
| `NestFiles`, `NestReader` | Read and check `nests/<name>.yml` |
| `NestEditor` | Changes a file for a command, and reads it again at once |
| `Nest` | What the file says: places, conditions, waves, rewards, opening. An immutable record |
| `Nests` | Every nest whose file is right, and the mistakes of the others |
| `EntryRules` | Who may enter, and the reason of a refusal. Knows nothing of Paper |
| `Doorway` | The ways in: the frame for the leader and the invited players, and the staff |
| `Expedition` | One group: members, invited players, leader, difficulty, state |
| `ExpeditionService` | The only class that starts, finishes and stops an expedition |
| `WaveProgress` | What is left in one wave, and when the next monster appears. Knows nothing of Paper |
| `WaveSpawner` | Makes the monsters appear, and follows their death |
| `Rewards` | What each member receives |
| `NestMenu`, `InviteMenu`, `DifficultyMenu`, `CalendarMenu` | The menus of `core`, recognized by their object |

### The life of an expedition

```mermaid
stateDiagram-v2
    [*] --> Hall: first player arrives
    Hall --> InProgress: the leader starts
    Hall --> Closed: 15 minutes, or empty
    InProgress --> Won: finish
    InProgress --> Closed: nobody left, 2 hours, or closed by the staff
    Won --> SideMission: unfinish
    SideMission --> Won: finish, no second reward
    SideMission --> Closed: nobody left, or 2 hours
    Won --> Closed: 8 minutes, or empty
    Closed --> [*]: waves stopped, monsters removed, players out, reset
```

Every way out goes through `Closed`. Version 5 cleans the nest in five different places, and each one forgets something.

### A wave

```mermaid
sequenceDiagram
    participant Map as Command block
    participant Command as /essaim
    participant Spawner as WaveSpawner
    participant Mythic as MythicMobs

    Map->>Command: spawner activate crypte crypte2
    Command->>Spawner: start(crypte, crypte2)
    loop until every monster has appeared
        Spawner->>Mythic: spawn
    end
    Mythic-->>Spawner: a monster is gone
    Note over Spawner: nothing to spawn, nothing alive
    Spawner->>Command: actions of the wave, one after the other
    Command->>Map: a block of redstone opens the door
```

### The file

One file for each nest, see [ADR 0001](../adr/0001-one-file-for-each-nest.md).

```yaml
name: { fr: "Bunker de Latus", en: "Latus Bunker" }
icon: DEEPSLATE_BRICKS
rating: 9
open: true
opening: { days: [SUNDAY], wait: 1h }
conditions:
  - { type: level, minimum: 10, who: leader }
  - { type: item, item: some_item_id, who: all }
rewards: { tokens: 12, experience: 500, item: toxic_secretion, pet: fireland.pet.aberration }
key: { item: latus_bunker_key, door: -35 -6 -291 }
places:
  hall: -55.5 -6 -137.5
  entrance: { world: world, at: 32 58 574 }
signals:
  reset: -64 11 -177
  solo: -58 11 -177
  start: -61 11 -177
  difficulty: [-46 14 -217, -44 14 -217, -42 14 -217]
waves:
  bunker1:
    monster: Infecte
    amount: 10
    follows-group-size: true
    at: -56 -6 -188
    first-delay: 0
    delay: 0
    delay-factor: 1
    actions: ["essaim setblock -55 11 -183 redstone_block", "wait 1s", "say Next room"]
```

A position is written on one line, as in a command, so the file keeps this shape when the plugin writes it.

`rating` is the difficulty from 1 to 12, shown as skulls. It also gives the order of the calendar, so the carrier hold comes
just before the Latus bunker. `config.yml` holds the values common to all nests: the 15 and 8
minutes, the two hours, the size factors, the bonus of each difficulty, and the world.

### Table

| Table | Content |
|---|---|
| `nest_completions` | Player, nest, last success, last reward, number of successes, pet won. One row for each player and nest |

It is a session of `core`, so a menu never waits for the database. The success, the tokens, the experience and the trophy are
all saved with the world: after a crash, either all of them stay or none.

The pet follows the same rule. Its permission is never written in LuckPerms: a connected player has it because the table says so. A
player who already has the pet, for example bought, does not win it again.

Nothing is copied from `player_essaim_log` and `player_essaim_rewards`, because the reset before the opening clears them.

### Events

`ExpeditionStartedEvent`, `ExpeditionWonEvent` and `ExpeditionLostEvent`, with the nest, the difficulty, the players, the
duration and the reward. The `plugin` module sends them to `analytics`, which can then answer "is this nest worth playing?".

### Commands

The command blocks of the map and 246 waves use `/essaim`. Those lines keep their exact syntax, and they work from a command
block and from the console. `/nest` is another name of the same command.

| Command | Who | What it does |
|---|---|---|
| `spawner activate <nest> <wave>` | The map | Starts a wave |
| `spawner stop <nest> <wave>` | The map, administrators | Stops a wave and removes its monsters, without its actions. New |
| `setblock <x> <y> <z> <block>` | The map | Places a block in the world of the nests |
| `finish`, `unfinish`, `reset <nest>` | The map, administrators | The end, the side mission, the reset |
| `open`, `close <nest>` | Administrators | `close` brings the group back to the entrance |
| `info <nest>` | Administrators | The group, its waves, and the mistakes of the file |
| `create <nest>`, `remove <nest>` | Administrators | `remove` asks for a confirmation, and is refused while a group is inside |
| `set <place> <x> <y> <z> <nest>` | Administrators | Moves a place, the key door included |
| `spawner create`, `remove`, `list` | Administrators | The waves of a nest |
| `frame <nest>` | Administrators | Makes the frame in front of them an entrance. New |
| `forcejoin <nest> <player>` | Administrators | Adds a player, without the rules of faction, permission and waiting, even after the start. The player then arrives beside the leader |
| `forcekick <player>` | Administrators | Brings a player back to the entrance |
| `reload` | Administrators | Reads the files again. A group that is inside keeps its nest as it was on arrival. New |

`/essaim join <nest> <code>` disappears: the invited player clicks the frame in front of the nest, and joins the group once.

| Permission | Who | Before |
|---|---|---|
| `fireland.nest.manage` | Administrators | `fireland.essaim.admin`, `fireland.command.essaim` |
| `fireland.nest.access.<nest>` | Given by a rank or a quest | `fireland.essaim.access.<nest>` |

## Edge cases

The last column says where a rule comes from: **decided** in the features document or the plan, **today** when version 5 already
does it, **proposed** when it is new in this document.

### Group and invitations

| Case | What happens | |
|---|---|---|
| The invited player has no permission, is waiting, or lacks a condition for all | Refused, with the reason for both players | Decided |
| The invited player is in another faction | Refused. Only `forcejoin` allows it | Decided |
| The invited player is far away | They walk to the frame of the nest. The invitation never teleports | Decided |
| The invited player comes too late | Refused after the start. If the group is gone, they lead a new one. An invitation lasts as long as the group waits in the hall, 15 minutes at most | Proposed |
| The invited player joined, then left | They need a new invitation | Decided |
| The group is full, or started, during the ten seconds | Refused, and the player does not move | Decided |
| A member of the faction is away | Shown as disconnected, cannot be invited | Decided |
| Two leaders arrive at the same moment | The second one is refused and does not move | Today |
| The conditions are lost during the ten seconds, for example the item is dropped | They are checked again on arrival | Proposed |
| The player enters combat during the ten seconds | Refused on arrival | Proposed |
| The player is already in another nest | Refused | Proposed |
| The item of a condition | Checked, not taken. Any item of the catalog or any material | Today |
| "Leave" in the hall | Brought to the entrance. The nest is free if nobody is left | Decided |
| The leader leaves or dies | The oldest member becomes the leader, with a message | Today |
| A member leaves the faction, or it is disbanded | They stay in the group until the end | Proposed |

### Expedition

| Case | What happens | |
|---|---|---|
| The leader clicks "start" again during the expedition | Nothing, the button is not there any more | Proposed |
| A member dies | They leave the group without reward and go to their respawn point | Today |
| A death cancelled by another plugin, such as a revival | Does not count | Proposed |
| The moon sets while the menu of the difficulties is open | Checked again at the click, and refused | Proposed |
| "Leave" during the expedition | Allowed in Échappatoire without reward, refused in the two others | Decided |
| The two hours are over | Brought to the entrance, inventory kept, no reward | Decided |
| The two hours are over during a side mission | The same, but the reward was already given | Proposed |
| A side mission starts after the two hours | Refused, and the countdown to open the chests goes on | Proposed |
| Everybody is dead | Lost, and the nest is reset | Today |
| Items stay on the ground after the group | Erased when the group is over. A survivor can pick them up before | Decided |
| Death after the end, in Échappatoire | The inventory is kept until the way out | Decided |
| Half of the pocket money at death | Lost in every difficulty, this is the rule of `economy` | Today |
| The connection drops during the expedition | The player dies, with the rule of the difficulty for the inventory | Decided |
| The connection drops in the hall or after the end | No death. They leave the group, and are at the entrance when they come back | Proposed |
| A planned restart, or a kick by the staff | No death. The group is lost, without reward | Decided for a restart, a kick proposed |
| Any other kick, such as a second connection with the same account | The same as a connection that drops | Proposed |
| A crash | The group is lost. Players and rewards go back to the last save, and players return to their respawn point | Decided |
| A player reconnects in the world of the nests, without a group | Sent to their respawn point. A member of the staff in creative or spectator mode stays | Decided, staff proposed |
| A member leaves the world in another way | They leave the group without reward | Today |
| A member of the staff in creative mode disconnects | They leave the group without dying | Today |

### Waves

| Case | What happens | |
|---|---|---|
| Defeat while monsters still have to appear | The wave stops. The next group finds an empty nest | Decided |
| A monster disappears without being killed | It counts as killed, so the group is never stuck | Today |
| A monster cannot appear, even the last one | The same, and the log says where | Proposed |
| MythicMobs does not know a monster of the file | The nest stays closed, with the reason | Proposed |
| A wave is started twice | Ignored while it is active | Today |
| A wave is started without a group, for a test | It works, with the number of the file | Today |
| Two nests have a wave with the same name | They are different waves | Proposed |
| The group is reset during the pause of an action | The next actions do not run | Proposed |
| The server crashes with monsters alive | They are never saved with the world, so none is left | Proposed |

### End, rewards and keys

| Case | What happens | |
|---|---|---|
| `finish` twice | One reward | Proposed |
| `finish` while the group is in the hall, or without a group | Refused, with a message in the log | Proposed |
| The eight minutes are over | Everybody is brought to the entrance | Decided |
| Inventory full for the trophy | It falls at the feet of the player, and only they can take it | Proposed |
| Leaving the nest | Five seconds without giving or receiving damage | Decided |
| The nest is closed with a group inside | Brought to the entrance, inventory kept, no reward | Decided |
| The key is used before the start | Nothing, and the key is kept | Proposed |
| The key is used on another door, or in another world | Nothing, and the key is kept | Proposed |
| The key of a nest that has no door | The nest says so in `info`, and works without it | Proposed |
| The key is renamed | Recognized by its identifier | Decided |
| The right door, already open | The key is kept | Today |
| The frame | It carries the name of its nest in hidden data. A coral renamed with an anvil does nothing | Proposed |

## Bugs of version 5

Found by reading the code, not tried in the game. The first four can touch the whole server.

| Effect | Cause |
|---|---|
| The database ends up blocked | Eight queries never give their connection back (`EssaimRepository`) |
| MythicMobs can stop | Its instance is closed after each wave starts (`SpawnerManager:148`) |
| A double right click on any entity is blocked everywhere, for example on a merchant | The delay of 500 ms runs before the check of the frame (`EssaimEventHandler:310`) |
| A typing mistake in `/essaim set` or `spawner create` can stop the next start of the plugin | It creates an open nest without places, and nothing catches the error (`EssaimManager:138`) |
| Monsters stay after a defeat and add up with the next ones | The task that makes them appear is never stopped (`SpawnerManager:197`) |
| A door can stay closed for ever | The last monster cannot appear, and the end of the wave is not checked (`SpawnerManager:218`) |
| The leader can reset the rooms during the expedition | The reset comes before the check "already started" (`EssaimService:171`) |
| Experience and trophies are given twice after a side mission | A second `finish` pays again what has no delay (`EssaimService:185`) |
| A condition of level always refuses | It reads the level of Minecraft, always zero, instead of the one of Fireland (`LevelCondition:34`) |
| Anybody who knows the code enters without invitation | The same code for everybody, written in the public repository (`EssaimGroup:57`) |
| Permission and waiting of an invited player are not checked | `EssaimCommandManager:709` |
| A player is teleported into a full or started group, without being in it | The answer of the group is ignored (`GroupManager:75`) |
| `forcejoin` fails in the same way after the start, and says that it worked | The same line |
| "Leave" frees the nest with the player still inside | `EssaimEventHandler:650` |
| After the eight minutes, the players are locked in the nest | The group is removed and nobody is teleported (`EssaimService:334`) |
| The next group only sees "leave" | The end of the nest is not cleared when it empties in another way |
| Death after the end loses the inventory in Échappatoire | `EssaimGroup:313` only looks at an expedition in progress |
| The first two difficulties give the same reward | `EssaimGroup:293` |
| The key of the carrier hold opens nothing | It looks for a name that does not exist (`EssaimEventHandler:821`) |
| A key used on an iron door of another world fails with an error | Two places of different worlds are compared (`EssaimEventHandler:845`) |
| `/essaim set key` is suggested, then refused | `EssaimCommandManager:885` |
| A coral renamed with an anvil in any frame is an entrance | The nest is found by the displayed name (`EssaimEventHandler:343`) |
| A delay of reward in hours, such as `12h`, lasts a week | Only days, weeks and months are read (`CooldownType:35`) |
| Changing the order of the rewards mixes their delays | They are remembered by their position (`EssaimRewardService:68`) |
| The same refusal is shown twice, and an event says "0 minutes" | `EssaimEventHandler:498` |
| The calendar shows a waiting time a thousand times too short, and never an event as done | `MenuEssaim:228` and `:243` |
| The calendar reads the file and the database for each nest at each opening | `MenuEssaim:140` |
| Changes made by hand in `essaim.yml` are lost | The file is written 13 times at each save of the world (`EssaimEventHandler:1044`) |

## Tests

Written before the code:

- **Entry:** each refusal alone, for the leader and for an invited player, then again after the ten seconds.
- **Invitations:** another player, a second use, a click after the start or the end, a full group.
- **Expedition:** each arrow of the diagram, and that every one that ends clears the waves, the monsters and the group.
- **Waves:** the number for one to four players, the factor of the delay, a stop before the last monster, and a last monster
  that cannot appear.
- **Rewards:** the sixth and the seventh day, `finish` twice, a side mission, a pet already owned, with a fake clock.
- **Lune de Sang:** just before and after the moon rises and sets, and an expedition that goes on after sunrise.
- **Opening:** the minute before and after midnight, and the change of hour in March and October.
- **Files:** each kind of mistake closes only its nest, the converted files are valid, and every item exists in the catalog.
- **Table:** on a real MariaDB, what is read is what was written.

What only the Docker server can show: the command blocks with the new command, the monsters of MythicMobs, the permission of
ReviveMe, the bonus of the chests, and one complete nest with bots.

## Installing it

These steps go in [upgrade.md](../../../docs/upgrade.md) with the code:

1. Rename the two permissions in LuckPerms.
2. Convert the `essaim.yml` of the server. The one of the repository is older: it does not have the carrier hold.
3. Put the frames again with `/essaim frame <nest>`, which writes the hidden data on the frame in front of the administrator.
4. Remove the pets won in the nests, because the reset before the opening clears them.

Two nests under construction, `abysses` and `territoire-du-yōkai`, are marked as open with one wave each. The second one also
has the difficulty signals of the nuclear power plant. The conversion closes both. The warehouse has no difficulty signal, and
shares its `solo` signal with the infested building: to check on the map.

## Decided

Answered on 2026-12-23:

1. **Leaving during the expedition:** allowed in Échappatoire, without reward, and refused in the other difficulties. Otherwise
   anyone could flee with their inventory.
2. **Maximum duration:** two hours, so a group cannot block a nest all day.
3. **Better chests:** 2 more points of chance in Étreinte Mortelle and 4 in Lune de Sang, added to the boosters, which give 1, 2
   or 3.
4. **Lune de Sang:** open, but only during a blood moon. This makes it different from Étreinte Mortelle, which already takes the
   inventory and the revival.
5. **Keys:** they work during the expedition, because the side rooms are often part of it.
6. **Entering in combat:** refused, so a nest is not a way to escape a fight. Allowed when infected.
7. **Experience:** once a week, like the tokens.
8. **The map without command blocks:** groups of waves, and commands instead of the `start` signal, wait for a 6.0.X, because
   they need changes on the map.
9. **The English name in the game:** "Nest" everywhere. The invoices of tokens say "Swarm" today and change with the code.
10. **The diamond sword of the Latus bunker:** each member still needs one. The condition comes from version 5 and its reason is
    forgotten, so it stays until the staff decides otherwise. It is in `nests/bunker-de-latus.yml`.
