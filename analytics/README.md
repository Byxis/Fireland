# analytics

What happens on the server, kept to balance the game: deaths, kills, creatures, PhatLoots, playtime, and later money and
essaims. This module
only uses `core`.

- Design: [RFC 0001, the analytics module](docs/rfc/0001-analytics-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions: [ADR 0001, one table for every fact](docs/adr/0001-one-table-for-every-fact.md)

## Recorded facts

| Type | Subject | Amount |
|---|---|---|
| `DEATH` | What killed the player, such as `zombie` or `fall` | |
| `KILL` | | |
| `CREATURE_KILLED` | The creature in MythicMobs, such as `Infecte` | How many in the last five minutes |
| `LOOT_TAKEN` | The name of the PhatLoot | |
| `SESSION` | | Minutes connected |

`/stats top CREATURE_KILLED` shows the total of each creature. `count` shows rows, so use the total to count creatures.

## Record a fact

List the types of your module in an enum that implements `FactType`. The names are stored, so never change them.

```java
analytics.facts().record(ShopFactType.ITEM_BOUGHT, player, "ak47", new BigDecimal("1500"));
```

Nothing is written at once, so this never slows the game. Give the types to `analytics.command(...)` too, so that `/stats top`
and `/stats heatmap` know them.

## Commands

| Command | Permission |
|---|---|
| `/stats count [days]` | `fireland.analytics.view` |
| `/stats top <type> [days] [version]` | `fireland.analytics.view` |
| `/stats flush` | `fireland.analytics.view` |
| `/stats scan <world> <layer> <yMin> <yMax> [x2 or x4]` | `fireland.analytics.map` |
| `/stats upscale <world> <layer> <x2 or x4>` | `fireland.analytics.map` |
| `/stats heatmap <world> <layer> <type or ALL> [days]` | `fireland.analytics.map` |
| `/stats test <world> <layer> [radius] [count]` | `fireland.analytics.map` |

The area of the maps is in `config.yml`, section `analytics.map`. The images are saved in the folder of the plugin.
