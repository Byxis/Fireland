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
        zoneTask["<b>ZoneTask</b><br/>[Component]<br/>Each second: gains, captures, what the players see"]:::inside
        zones["<b>Zones</b><br/>[Component]<br/>Who holds the zones, in memory"]:::inside
        bounties["<b>Bounties</b><br/>[Component]<br/>The money offered for the players, in memory"]:::inside
        factions["<b>Factions</b><br/>[Component]<br/>Every faction, in memory"]:::inside
        repository["<b>FactionRepository, ZoneRepository, BountyRepository</b><br/>[Component]<br/>Reads and writes the tables"]:::inside
    end
    file[("<b>factions.yml, bunkers.yml, zones.yml</b>")]:::outside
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
    commands -- Show the owners --> zones
    zoneTask -- Changes the owners --> zones
    zoneTask -- Pays the gains --> treasury
    zoneTask -- Finds the players who can capture --> factions
    listeners -- Free and save --> zones
    zones --> repository
    commands -- Offer money --> bounties
    listeners -- Pay the killer, save --> bounties
    bounties -- Find the allies --> factions
    bounties --> repository
    factions --> repository
    memberships -- Ask the level --> progression
    memberships -- Take the price of a creation --> economy
    treasury -- Takes and gives money --> economy
    zoneTask -- Gives the tokens --> economy
    bounties -- Takes and gives money --> economy
    zoneTask -- Asks the level, gives experience --> progression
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

## A capture

```mermaid
sequenceDiagram
    participant T as ZoneTask
    participant R as ZoneRadar
    participant C as Capture
    participant V as ZoneView
    participant Z as Zones
    participant L as ZoneListener
    loop Each second, for each zone
        T->>R: Who is in the circle, and around it?
        T->>C: Advance by one second
        T->>V: Show the points
        opt 100 points
            T->>Z: The zone has a new owner
            Z->>L: ZoneCapturedEvent
            L->>L: Announce it
        end
    end
    Note over Z: Saved with the treasuries, on PlayerDataSaveEvent
```

The owners, the last day paid, the treasuries and the tokens are saved at the same moment. After a crash, a gain that was not saved
is paid again, because the zone also forgot that it was paid.
