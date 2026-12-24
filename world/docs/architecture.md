# Architecture of world

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).
Only the parts already moved here are drawn.

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    paper["<b>Paper</b><br/>[External system]<br/>Blocks, creatures and time"]:::outside
    worldguard["<b>WorldGuard, WGRegionEvents</b><br/>[External systems]<br/>Regions, and the players who cross them"]:::outside
    plugin["<b>src</b><br/>[Container: Java]<br/>Links the modules"]:::outside
    subgraph world ["world [Container]"]
        safezone["<b>safezone</b><br/>[Component: Paper, WorldGuard]<br/>Who is inside, the exit and the auctions"]:::inside
        respawn["<b>respawn</b><br/>[Component: Paper, sessions]<br/>Last safe zone, bases, first join, /safezone"]:::inside
        places["<b>SafeZoneSettings</b><br/>[Component: Java]<br/>Reads and checks safe-zones.yml"]:::inside
        note["<b>note</b><br/>[Component: Paper, JDBC]<br/>The notes, their book and their window, /fnote"]:::inside
        ambience["<b>ambience</b><br/>[Component: Paper, sessions]<br/>Night, blood moon, sounds and seats, /ambientsound"]:::inside
        protection["<b>protection</b><br/>[Component: Paper]<br/>Blocked blocks, crafts and creatures"]:::inside
        settings["<b>WorldSettings</b><br/>[Component: Java]<br/>Reads and checks world.yml"]:::inside
    end
    database[("<b>MariaDB</b><br/>[External system]<br/>world_players, world_notes")]:::outside

    player -- Reads --> note
    staff -- Writes --> note
    player -- Sits, listens --> ambience
    paper -- Asks before each action --> protection
    paper -- Gives the time --> ambience
    worldguard -- Announces the borders --> safezone
    safezone -- SafeZoneEnteredEvent --> respawn
    plugin -- Asks who is sheltered --> safezone
    plugin -- Gives the nation of a player --> respawn
    places -- Configures --> safezone
    places -- Configures --> respawn
    respawn -- JDBC --> database
    settings -- Configures --> ambience
    settings -- Configures --> protection
    note -- JDBC --> database
    ambience -- JDBC --> database

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```

`WorldModule` creates these parts and gives them to the plugin. It is the only class that knows all of them.
