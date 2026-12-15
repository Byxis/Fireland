# Architecture of progression

The components of the module, with the [C4 model](https://c4model.com). The other modules are in the
[architecture of the plugin](../../docs/architecture.md).

```mermaid
flowchart TD
    game["<b>Paper, MythicMobs, WGRegionEvents</b><br/>[External systems]<br/>Deaths, clicks, regions"]:::outside
    subgraph module ["progression [Container]"]
        listeners["<b>Listeners</b><br/>[Component]<br/>Turn the events into actions"]:::inside
        menus["<b>Commands, menus and dialogs</b><br/>[Component]<br/>What the players open"]:::inside
        levels["<b>Levels, LevelRewards</b><br/>[Component]<br/>Experience, shops, rewards"]:::inside
        nations["<b>Nations, NationShop</b><br/>[Component]<br/>Choice, ranks, prices"]:::inside
        quests["<b>Quests</b><br/>[Component]<br/>Draw, progress, bonus"]:::inside
        grades["<b>GradeMessages</b><br/>[Component]<br/>Messages of the paid ranks"]:::inside
        progress["<b>PlayerProgress</b><br/>[Component]<br/>All that is stored for a player"]:::inside
    end
    files[("<b>Configuration files</b>")]:::outside
    economy["<b>economy</b><br/>[Container]<br/>Money, tokens, boosters"]:::outside
    items["<b>items</b><br/>[Container]<br/>Creates the weapons"]:::outside
    core["<b>core</b><br/>[Container]<br/>Sessions, saved in MariaDB"]:::outside

    game --> listeners
    listeners --> levels
    listeners --> nations
    listeners --> quests
    listeners --> grades
    menus --> levels
    menus --> nations
    menus --> quests
    menus --> grades
    quests -- Gives experience --> levels
    levels -- Pays through --> economy
    nations -- Sells through --> economy
    quests -- Pays through --> economy
    levels -- Asks a weapon --> items
    levels --> progress
    nations --> progress
    quests --> progress
    progress -- Is a session of --> core
    files -- Are read at the start by --> module

    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
