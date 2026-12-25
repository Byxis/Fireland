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
- MariaDB, see [why](core/docs/adr/0001-mariadb-only.md)
- Vault, ProtocolLib, WorldGuard and WGRegionEvents

## Modules

- [core](core): database, messages, commands and known players. It has no game rule and knows no other module.
- [analytics](analytics): statistics, maps and heatmaps.
- [hub](hub): what touches every module, or belongs to none of them. For now, the first connection, the language, the
  main menu, the sidebar, the mentions of the chat, the planned restart and the commands of the staff.
- [items](items): every item of the game, by its identifier.
- [survival](survival): what acts on the body of a player: thirst, infection, broken legs, stealth, combat, equipment and backpacks.
- [trade](trade): the shops, the workshop and the recycling. For now, the rotation of the skins.
- [world](world): the notes, the ambience and the protected blocks of the map.
- [src](src): the plugin, which starts and links the modules, and the shops and the workshop until they move to [trade](trade).

The [documentation](docs/README.md) explains the architecture, the designs and the decisions.

## Build

```sh
./gradlew assemble
```

The jar is written to `build/libs/`. Any JDK from version 22 works.

## Deploy

```sh
./gradlew deploy
```

This is the only command that uploads the jar to the production server. It reads `firelandSftpUsername` and
`firelandSftpPassword` from `gradle.properties` in your Gradle user home, never from this repository.

## Test server

Docker builds the plugin and starts a Paper server with its database. See [docker/README.md](docker/README.md).

## Code quality

Checkstyle, PMD and SpotBugs run on every pull request. Checkstyle errors fail the build, the other two only write
reports in the `build/reports/` folder of each module. Their rules are in [config](config).

```sh
./gradlew build
```

This also runs the tests, which need Docker for their database.

## Credits

- Developer: Byxis_
- Artist: Fyrelix
- Testers: the Fireland community

[Join the Discord server](https://discord.gg/GagAyGEbNF)
