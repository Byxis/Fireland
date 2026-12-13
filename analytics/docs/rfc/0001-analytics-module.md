# RFC 0001: the analytics module

- Status: draft, accepted when its pull request is merged
- Date: 2026-12-13

## Goal

Move the statistics into their own module, and prepare them to answer questions such as "is this essaim worth playing?" or "is
this price right?".

| | Today | v6 |
|---|---|---|
| Recorded | Deaths, kills, opened chests | The same, with the cause of a death. Other modules can add their own facts |
| Kept | Forever | Two years |
| Server version | Unknown | Written on each row, to compare two versions |
| Tools | Count, map, heatmap | The same, and a ranking: `/stats top` |
| Language | French | French and English |

Left out:

- The facts about money, shops and essaims. Each one is added with its own module, and its RFC says what to measure.
- The drawing of the maps and the heatmaps does not change. It is moved, and it gets tests.

## Design

### A fact

Everything is recorded the same way, as a fact:

| Field | Example: a death | Example: a purchase, later |
|---|---|---|
| Type | `DEATH` | `ITEM_BOUGHT` |
| Subject | `zombie` | `ak47` |
| Amount | none | `1500` |
| Player, position, date, server version | filled in | filled in |

`/stats top` groups the facts of one type by subject. It shows how many there are, how many players are concerned, and the total
and average amount. The same command will therefore rank the causes of death, the best selling items and the rewards of the
essaims. [ADR 0001](../adr/0001-one-table-for-every-fact.md) explains this choice.

### Classes

| Class | Role |
|---|---|
| `AnalyticsModule` | Creates the classes below, starts and stops them. The only class the plugin has to know |
| `FactType` | An interface, like `MessageKey`: each module lists its types in an enum |
| `Fact` | One immutable record |
| `FactRecorder` | Keeps the new facts in memory, then writes them together |
| `FactRepository` | The only class with SQL |
| `DeathListener`, `ChestListener` | Record what the game announces |
| `StatsCommand` | `/stats`, with Brigadier |
| `map` package | The scan, the images and the heatmaps that exist today |

### Facts of the other modules

`analytics` only knows `core`, so it cannot listen to the events of `economy` or `essaim`. The `plugin` module knows everyone, so
it holds the small listeners that turn an event into a fact.

```mermaid
flowchart LR
    game["Paper and PhatLoots"] -- deaths, chests --> analytics["<b>analytics</b><br/>FactRecorder"]
    economy["<b>economy</b>"] -- publishes --> event(["an event"])
    event -- reaches --> plugin["<b>plugin</b><br/>a small listener"]
    plugin -- records a fact --> analytics
    analytics -- every five minutes --> database[("analytics_facts")]
```

### Table

```sql
CREATE TABLE analytics_facts (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    type           VARCHAR(50)    NOT NULL,
    subject        VARCHAR(100)   NULL,
    amount         DECIMAL(15, 2) NULL,
    player         CHAR(36)       NOT NULL,
    world          VARCHAR(64)    NOT NULL,
    x              INT            NOT NULL,
    y              INT            NOT NULL,
    z              INT            NOT NULL,
    occurred_at    DATETIME       NOT NULL,
    server_version VARCHAR(20)    NOT NULL,
    INDEX by_type (type, occurred_at),
    INDEX by_date (occurred_at)
);
```

The old table `analytics_logs` is not read any more. Its rows are not copied, because the data is reset before the reopening.

### Commands

| Command | What it does | Permission |
|---|---|---|
| `/stats count [days]` | Number of facts for each type | `fireland.analytics.view` |
| `/stats top <type> [days] [version]` | **New.** Ranking by subject | `fireland.analytics.view` |
| `/stats heatmap <world> <layer> <type or ALL> [days]` | Draws a heatmap | `fireland.analytics.map` |
| `/stats scan <world> <layer> <yMin> <yMax> [x2 or x4]` | Draws the map | `fireland.analytics.map` |
| `/stats upscale <world> <layer> <x2 or x4>` | Enlarges a map | `fireland.analytics.map` |
| `/stats test <world> <layer> [radius] [count]` | Heatmap with invented openings | `fireland.analytics.map` |
| `/stats flush` | Writes the waiting facts now | `fireland.analytics.view` |

Both permissions are for operators by default. They replace `fireland.command.stats`, which must be changed in LuckPerms.

The ten names of chests that the code lists today disappear: the subject is the name given by PhatLoots. A new kind of chest
therefore works without any change. The filters `LOOT`, `KILL` and `DEATH` become the types `CHEST_OPENED`, `KILL` and `DEATH`.

## Edge cases

| Case | What happens |
|---|---|
| The database does not answer | The facts stay in memory for the next write |
| The database does not answer for hours | At most 50,000 facts are kept. The oldest are dropped, and the log says how many |
| The server stops | The waiting facts are written before the database closes |
| The server crashes | At most five minutes of facts are lost |
| A player kills themselves | One death, no kill |
| A player is killed by another one | A death with the subject `player`, and a kill |
| PhatLoots is not installed | Deaths and kills are still recorded |
| A fact is older than two years | It is deleted once a day, in small groups so the database stays available |
| Two scans at the same time | The second one is refused, as today |
| The name of a layer contains a path, such as `../` | The command refuses it |
| The map settings are invalid | A clear message, as today |
| The plugin stops during a scan | The scan stops, and no half-drawn map is saved |

## Tests

Written before the code:

- **Recorder:** a failed write keeps the facts, the limit drops the oldest, and stopping writes everything.
- **Repository:** on a real MariaDB, with the ranking, the filters by date and version, and the deletion after two years.
- **Listeners:** a death, a suicide, a kill, and the cause.
- **Maps:** the conversion between blocks and pixels, the size limits, and the color of a heatmap on a small image.
- **Command:** each permission, and each wrong argument.

The scan of a real world stays a manual check on the Docker server.

## Open questions

1. **The cause of a death.** Proposed: record it, for example `zombie`, `player` or `fall`. It shows what kills
   players too often.
2. **`/stats top`.** Proposed: add it now, with deaths and chests, so it is ready when money and essaims arrive.
