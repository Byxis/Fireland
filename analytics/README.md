# analytics

What happens on the server, kept to balance the game: deaths, kills, PhatLoots, and later money and essaims. This module
only uses `core`.

- Design: [RFC 0001, the analytics module](docs/rfc/0001-analytics-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions: [ADR 0001, one table for every fact](docs/adr/0001-one-table-for-every-fact.md)

## Record a fact

List the types of your module in an enum that implements `FactType`. The names are stored, so never change them.

```java
analytics.facts().record(ShopFactType.ITEM_BOUGHT, player, "ak47", new BigDecimal("1500"));
```

Nothing is written at once, so this never slows the game.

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
