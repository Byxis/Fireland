# Architecture of faction

The components of the module, with the [C4 model](https://c4model.com). The other modules are in the
[architecture of the plugin](../../docs/architecture.md).

```mermaid
flowchart TD
    game["<b>Paper, WeaponMechanics</b><br/>[External systems]<br/>Chat, hits, shots, joins"]:::outside
    subgraph module ["faction [Container]"]
        commands["<b>Commands, menus and dialogs</b><br/>[Component]<br/>What the players open"]:::inside
        actions["<b>FactionActions</b><br/>[Component]<br/>Do what a player asks, and answer"]:::inside
        memberships["<b>Memberships</b><br/>[Component]<br/>Invitations, members, roles"]:::inside
        treasury["<b>Treasury</b><br/>[Component]<br/>Money, levels, perks"]:::inside
        listeners["<b>Listeners</b><br/>[Component]<br/>Announcements, chat, names, skins, allies"]:::inside
        bunkers["<b>bunker package</b><br/>[Component]<br/>Visits, upgrades, chests, machines, looks"]:::inside
        factions["<b>Factions</b><br/>[Component]<br/>Every faction, in memory"]:::inside
        repository["<b>FactionRepository</b><br/>[Component]<br/>Reads and writes the tables"]:::inside
    end
    file[("<b>factions.yml, bunkers.yml</b>")]:::outside
    progression["<b>progression</b><br/>[Container]<br/>Levels of the players"]:::outside
    economy["<b>economy</b><br/>[Container]<br/>Pocket money"]:::outside
    items["<b>items</b><br/>[Container]<br/>What the machines make"]:::outside
    worldedit["<b>WorldEdit</b><br/>[External system]<br/>Schematics of the bunkers"]:::outside
    core["<b>core</b><br/>[Container]<br/>MariaDB, texts, commands"]:::outside

    game --> listeners
    commands --> actions
    actions --> memberships
    actions --> treasury
    memberships -- Change --> factions
    treasury -- Changes --> factions
    memberships -- Publish the events to --> listeners
    treasury -- Publishes the events to --> listeners
    listeners -- Read and save --> factions
    factions --> repository
    memberships -- Ask the level --> progression
    memberships -- Take the price of a creation --> economy
    treasury -- Takes and gives money --> economy
    repository --> core
    bunkers -- Find who can enter --> factions
    bunkers -- Pay the upgrades --> treasury
    bunkers -- Take the tokens --> economy
    bunkers -- Create the products --> items
    bunkers -- Paste --> worldedit
    bunkers -- Read and save --> core
    file -- Is read at the start by --> module

    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
