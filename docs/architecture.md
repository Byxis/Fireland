# Architecture

The diagrams follow the [C4 model](https://c4model.com): the context first, then the parts of the plugin. Each module shows
its own components in its documentation.

## Context

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]<br/>Plays in French or English"]):::person
    admin(["<b>Administrator</b><br/>[Person]<br/>Runs the server"]):::person
    paper["<b>Paper</b><br/>[External system]<br/>The Minecraft server"]:::outside
    fireland["<b>Fireland</b><br/>[System]<br/>The plugin that holds the rules of the game"]:::inside
    database[("<b>MariaDB</b><br/>[External system]<br/>Players, factions, tokens")]:::outside
    plugins["<b>Other plugins</b><br/>[External systems]<br/>LuckPerms, WorldGuard, MythicMobs, WeaponMechanics"]:::outside

    player -- Plays on --> paper
    admin -- Configures --> paper
    paper -- Sends events and commands --> fireland
    fireland -- Reads and writes --> database
    fireland -- Uses --> plugins

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```

## Containers

The plugin is one jar. It is built from modules, and the arrows are the only dependencies allowed between them.
[server-tests](../server-tests/README.md) stays outside: it starts a real server with this jar, and bots play on it.

```mermaid
flowchart TD
    subgraph jar ["Fireland.jar [System]"]
        plugin["<b>src</b><br/>[Container: Java]<br/>Starts and links the modules"]:::inside
        analytics["<b>analytics</b><br/>[Container: Java]<br/>Statistics, maps and heatmaps"]:::inside
        items["<b>items</b><br/>[Container: Java]<br/>Every item, by its identifier"]:::inside
        economy["<b>economy</b><br/>[Container: Java]<br/>Money, tokens, bank and boosters"]:::inside
        progression["<b>progression</b><br/>[Container: Java]<br/>Levels, nations, quests and paid ranks"]:::inside
        faction["<b>faction</b><br/>[Container: Java]<br/>Factions, bunkers, zones and bounties"]:::inside
        survival["<b>survival</b><br/>[Container: Java]<br/>Thirst, infection, broken legs, stealth, combat, equipment and backpacks"]:::inside
        nest["<b>nest</b><br/>[Container: Java]<br/>The group expeditions"]:::inside
        notebook["<b>notebook</b><br/>[Container: Java]<br/>The notebook that each player fills"]:::inside
        trade["<b>trade</b><br/>[Container: Java]<br/>Shops, skins on sale, workshop and recycling"]:::inside
        world["<b>world</b><br/>[Container: Java]<br/>Safe zones, respawn, pass doors, heliport, notes, buried stashes, ambience and protected blocks"]:::inside
        common["<b>common</b><br/>[Container: Java]<br/>Helpers shared by the modules"]:::inside
        core["<b>core</b><br/>[Container: Java]<br/>Database, messages, commands, known players"]:::inside
        hub["<b>hub</b><br/>[Container: Java]<br/>What touches every module: restart, chat, sidebar, menu"]:::inside
    end
    database[("<b>MariaDB</b><br/>[External system]<br/>One database for the whole plugin")]:::outside

    plugin -- Uses --> analytics
    plugin -- Uses --> economy
    plugin -- Uses --> faction
    plugin -- Uses --> hub
    plugin -- Uses --> items
    plugin -- Uses --> nest
    plugin -- Uses --> notebook
    plugin -- Uses --> progression
    plugin -- Uses --> survival
    plugin -- Uses --> trade
    plugin -- Uses --> world
    plugin -- Uses --> common
    plugin -- Uses --> core
    analytics -- Uses --> core
    economy -- Uses --> common
    economy -- Uses --> core
    hub -- Uses --> analytics
    hub -- Uses --> common
    hub -- Uses --> core
    hub -- Uses --> economy
    hub -- Uses --> faction
    hub -- Uses --> items
    hub -- Uses --> nest
    hub -- Uses --> progression
    hub -- Uses --> survival
    hub -- Uses --> trade
    hub -- Uses --> world
    survival -- Uses --> common
    survival -- Uses --> core
    survival -- Uses --> items
    trade -- Uses --> common
    trade -- Uses --> core
    trade -- Uses --> economy
    trade -- Uses --> items
    world -- Uses --> common
    world -- Uses --> core
    world -- Uses --> economy
    world -- Uses --> items
    items -- Uses --> core
    nest -- Uses --> common
    nest -- Uses --> core
    nest -- Uses --> economy
    nest -- Uses --> items
    notebook -- Uses --> common
    notebook -- Uses --> core
    notebook -- Uses --> nest
    notebook -- Uses --> world
    progression -- Uses --> common
    progression -- Uses --> core
    progression -- Uses --> economy
    progression -- Uses --> items
    faction -- Uses --> common
    faction -- Uses --> core
    faction -- Uses --> economy
    faction -- Uses --> items
    faction -- Uses --> progression
    common -- Uses --> core
    core -- JDBC --> database

    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
