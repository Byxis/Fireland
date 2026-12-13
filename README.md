# Fireland

![Fireland logo](server-icon.svg)

Fireland is the Minecraft plugin behind the Fireland server, a survival game set on an island overrun by the infected.
Players explore, trade, level up and join factions. No client mod is needed, but the resource pack relies on Optifine
or an equivalent Fabric modpack.

## Features

| Area | Content |
|------|---------|
| Economy | Money, tokens, invoices, bank, server-wide boosters |
| Progression | Levels 1 to 100, nations, daily quests |
| Trade | Shops, crafting workshop, recycler |
| Survival | Infection, thirst, broken legs, discretion, backpacks and special equipment |
| Factions | Factions, bunkers, capture zones, bounties |
| Essaims | Group expeditions with waves of monsters, bosses and rewards |
| World | Pass doors, heliport, safe zones, notes |
| Analytics | Player statistics and heatmaps |

Commands and their permissions are declared in [plugin.yml](src/main/resources/plugin.yml).

## Requirements

- Paper 1.21.10
- Java 22 or newer
- MariaDB or MySQL
- Vault, ProtocolLib, WorldGuard and WGRegionEvents

## Build

```sh
mvn package
```

The jar is written to `target/`. Do not run `mvn install`: it uploads the jar to the production server.

## Test server

Docker builds the plugin and starts a Paper server with its database. See [docker/README.md](docker/README.md).

## Code quality

Checkstyle, PMD and SpotBugs run on every pull request to `master`. Their rules are in [config](config).

```sh
mvn package checkstyle:check
```

## Credits

- Developer: Byxis_
- Artist: Fyrelix
- Testers: the Fireland community

[Join the Discord server](https://discord.gg/GagAyGEbNF)
