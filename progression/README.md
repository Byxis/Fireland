# progression

Levels, nations, ranks, quests of the day and messages of the paid ranks. This module uses `core`, `common`, `economy` and `items`.

- Design: [RFC 0001, the progression module](docs/rfc/0001-progression-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions: [ADR 0001, game values in configuration files](docs/adr/0001-game-values-in-configuration-files.md)

## Use it

Call the services on the main thread. Nothing changes for a player who left.

```java
progression.levels().addExperience(player, ExperienceAction.ZONE_CAPTURE);
progression.levels().addExperience(player, 40);
progression.quests().record(player, new QuestAction.Buy(500));
double price = progression.nations().priceFor(player, Nation.STATE, 1000);
```

`addExperience` applies the booster, `grant` does not.

### Add a kind of quest

1. Add an action to `QuestAction` and a class that implements `Objective`.
2. Read it in `QuestFile`.
3. Call `quests().record(...)` where the action happens.

### Events

`LevelReachedEvent`, `NationChangedEvent`, `RankReachedEvent`, `QuestCompletedEvent` and `QuestsRenewedEvent`.

## Commands

| Command | Other names | Permission |
|---|---|---|
| `/level` | `/lvl` | Everyone |
| `/level set or add <player> <amount>` | | `fireland.level.manage` |
| `/nation` | | Everyone |
| `/nation allow <player>` | | `fireland.nation.manage` |
| `/quests` | | Everyone |
| `/quests reset <player>` | | `fireland.quests.manage` |
| `/rank <paid rank> <message> <text>` | | `fireland.rank.manage` |

The staff can change only the connected players. A player has the messages of a paid rank with `fireland.message.<paid rank>`.

## Configuration

| File | Content |
|---|---|
| `experience.yml` | The points of the creatures and of the actions, the nation that each one favors, and the curve of the levels |
| `levels.yml` | The rewards, and the level that opens each shop |
| `nations.yml` | The kills of each rank, the discount and the price of a change |
| `quests.yml` | The quests and the bonus of the day |
| `quests_fr.yml`, `quests_en.yml` | The texts of the quests |
| `rank-messages.yml` | The messages of the paid ranks, the highest one first |

A mistake stops the start of the server, and the log names the file and the value.

## Tests

They need Docker, because they use a real MariaDB.
