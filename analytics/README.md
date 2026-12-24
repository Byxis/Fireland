# analytics

What happens on the server, kept to balance the game: deaths, kills, creatures, PhatLoots, shots, places, food, playtime
and the health of the server. This module only uses `core`: the item catalog is given to it as a function.

- Design: [RFC 0001, the analytics module](docs/rfc/0001-analytics-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions: [ADR 0001, one table for every fact](docs/adr/0001-one-table-for-every-fact.md)

## Recorded facts

| Type | Subject | Amount |
|---|---|---|
| `DEATH` | What killed the player, such as `zombie` or `fall` | |
| `KILL` | The item in the hand of the killer, such as `ak47` | |
| `CREATURE_KILLED` | The creature in MythicMobs, such as `Infecte` | How many in the last five minutes |
| `LOOT_TAKEN` | The name of the PhatLoot | |
| `LOOT_ITEM` | An item found in the PhatLoot | Quantity |
| `ITEM_CONSUMED` | The food or drink | |
| `WEAPON_HIT`, `WEAPON_HEADSHOT` | The weapon | Hits in the last five minutes |
| `WEAPON_DAMAGE` | The weapon | Damage in the last five minutes |
| `PRESENCE` | | One each minute, for a player in survival or adventure mode |
| `FIRST_JOIN` | | |
| `INFECTION_CAUGHT`, `INFECTION_CURED` | The infection, such as `MYCELIAL` | |
| `LEG_BROKEN` | | |
| `SESSION` | The language of the game, such as `fr-FR` | Minutes connected |
| `SERVER_PLAYERS`, `SERVER_TPS` | | Players connected and ticks per second, every five minutes, for the player `00000000-0000-0000-0000-000000000000` |

An item is named by its identifier in the catalog, by its material otherwise, and an empty hand is `hand`.

`/stats top CREATURE_KILLED` shows the total of each creature. `count` shows rows, so use the total for the types that add up.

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
