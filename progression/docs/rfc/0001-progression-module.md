# RFC 0001: the progression module

- Status: accepted
- Date: 2026-12-13

## Goal

One module knows how far a player has come: level, nation, rank and quests. The rules are the ones decided in the features
document, with the experience, the rewards and the quests in configuration files.

Left out:

- A new balance of the experience. The values stay the same, but they can now be changed without touching the code.
- The rule "no fight before level 10". This module answers the question, and `survival` blocks the damage.
- The right places of the quests "Errances" and "Tour radio". The map changed, so Alexis will set them in `quests.yml`.

## Design

### Services

| Service | What the other modules call |
|---|---|
| `Levels` | The level of a player, `addExperience`, and whether a level opens a shop |
| `Nations` | The nation and the rank, and the change of a price for a merchant |
| `Quests` | `record` an action: an item made, bought or sold |
| `GradeMessages` | Nothing, this one only listens to the game |

A module above, such as `trade`, calls `Quests.record` and `Levels.addExperience`. This module never knows a shop or an essaim.

### What happens when a zombie dies

```mermaid
flowchart LR
    mythic["MythicMobs<br/>a zombie dies"] --> listener["CreatureKillListener"]
    listener -- "type of the zombie" --> levels["Levels"]
    listener -- "one kill" --> nations["Nations"]
    listener -- "type of the zombie" --> quests["Quests"]
    config[("experience.yml")] -- "points, favored nation" --> levels
    levels -- publishes --> event(["LevelReachedEvent"])
    quests -- pays through --> economy["<b>economy</b>"]
```

### Configuration files

| File | Content |
|---|---|
| `experience.yml` | Points for each zombie, boss and action, the favored nation, and the curve of the levels |
| `levels.yml` | What each level gives and which shops it opens |
| `nations.yml` | The thresholds of the ranks, the prices to change, the discount |
| `quests.yml` | The quests and the bonus of the day |
| `quests_fr.yml` and `quests_en.yml` | The texts of the quests |
| `rank-messages.yml` | One message for each paid rank and each event, written by the staff |

A mistake in a file stops the start of the plugin, with the name of the file and of the wrong value. A server that starts with half of
its quests is harder to understand than one that says why it does not start. See
[ADR 0001](../adr/0001-game-values-in-configuration-files.md).

### Daily quests

Each player has four quests for a date. At midnight, or at the first connection of the day, a player whose quests have an older
date receives new ones. The clock is the one of the server, set to Paris time.

The seven kinds of quests (kill, interact, touch a given block, enter a region, craft, buy, sell) share one interface. A new kind
is one new class.

### Tables

| Table | Content |
|---|---|
| `progression_players` | Level, experience, nation, kills that count for the rank, right to choose a nation, date of the quests |
| `progression_level_rewards` | The rewards already taken |
| `progression_quests` | The four quests of each player, their date and their progress |
| `progression_quest_blocks` | The blocks already counted, so the same chest counts once |
| `progression_victims` | Who killed whom today, so the same victim gives points once a day |

The rank is not stored, because the kills give it. Everything else is one session of `core`, rewards included, so a reward and
what it changes are saved together. A paid change of nation waits for the same save as its money and its
tokens, so a crash undoes the whole sale or nothing.

### Events

`LevelReachedEvent`, `NationChangedEvent`, `RankReachedEvent`, `QuestCompletedEvent` and `QuestsRenewedEvent`.

### Commands

| Command | Who | What it does |
|---|---|---|
| `/level` | Players | Opens the menu of the levels |
| `/level set or add <player> <amount>` | Administrators | Changes the level or the experience |
| `/nation` | Players | Opens the choice, if they have the right or can pay for it |
| `/quests` | Players | Opens the quests of the day |
| `/quests reset <player>` | Administrators | New quests now |
| `/rank <paid rank> <message> <text>` | Administrators | Changes a message of a paid rank |

The choice of a nation and its payment are a Dialog of Paper, which calls the service. The hidden command `changeNation8484`
disappears.

## Edge cases

| Case | What happens |
|---|---|
| A neutral player gains experience | The normal amount, neither half nor one and a half |
| A quest or a craft gives experience | The normal amount, whatever the nation |
| A booster is active | The experience grows, and the kills that count for the rank do not |
| A player at level 100 | No more experience |
| One kill gives several levels | One message and one sound, for the last level |
| A zombie is not in `experience.yml` | No experience. The log says its name once |
| A weapon reward with a full inventory | Refused with a message, and the reward stays available |
| Two clicks on the same reward | The first one marks it as taken, so the second one is refused |
| The player pays to change nation, then leaves before choosing | The right is kept |
| The player pays to change nation | The nation they already have is not proposed |
| The player changes nation | The rank and its kills go back to zero |
| The server is off at midnight | The quests change at the next connection |
| The daily bonus is ready at midnight but was not taken | It is given, at the next connection if the player is away |
| A quest in several parts is not finished at midnight | It is one of the quests of the next day, with its progress |
| Midnight passes while the player is playing | New quests at once, with a message |
| A quest in several parts is finished | The next part is one of the quests of the next day |
| A quest was removed from the file | It is replaced for the players who had it |
| A player has several paid ranks | The highest one gives the message |
| A message contains `<player>` | It becomes the name. Links and commands are not allowed in these messages |

## Tests

Written before the code:

- **Levels:** the points needed at each change of slope, several levels at once, and the 125,375 points of level 100.
- **Nations:** each threshold, one kill before and one after, and the discount for each side.
- **Quests:** midnight, the change of hour in March and October, the draw without duplicate, where every quest can come out.
- **Files:** each kind of mistake gives a clear message, and the shipped files are valid.
- **Rewards:** a second claim is refused, and a full inventory keeps the reward.
- **Storage:** on a real MariaDB, what is read is what was written.

## Decided

1. **The daily bonus** that is ready but not taken before midnight is given automatically, because the player earned it.
2. **A quest in several parts that is not finished** at midnight comes back the next day with its progress.
3. **The messages of the paid ranks** are one text for each rank, written by the staff.
4. **The texts of the quests** are in one file for each language.
5. **"Tour radio"** has its three parts in order again, and "Massacre" has two.
