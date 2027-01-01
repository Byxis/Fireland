# Architecture of world

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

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
        door["<b>door</b><br/>[Component: Paper]<br/>The readers, who can use them, and the iron doors"]:::inside
        heliport["<b>heliport</b><br/>[Component: Paper]<br/>The destinations, their menu and the travels, /heliport"]:::inside
        travelSettings["<b>DoorSettings, HeliportSettings</b><br/>[Components: Java]<br/>Read and check doors.yml and heliport.yml"]:::inside
        note["<b>note</b><br/>[Component: Paper, JDBC]<br/>The notes, their book and their window, /fnote"]:::inside
        stash["<b>stash</b><br/>[Component: Paper, JDBC]<br/>The buried stashes, their crosses and the digging, /stash"]:::inside
        stashSettings["<b>StashSettings</b><br/>[Component: Java]<br/>Reads and checks stashes.yml"]:::inside
        envoy["<b>envoy</b><br/>[Component: Paper, JDBC]<br/>The daily supply drop, /envoy"]:::inside
        ambience["<b>ambience</b><br/>[Component: Paper, sessions]<br/>Night, blood moon, sounds and seats, /ambientsound"]:::inside
        protection["<b>protection</b><br/>[Component: Paper]<br/>Blocked blocks, crafts and creatures"]:::inside
        settings["<b>WorldSettings</b><br/>[Component: Java]<br/>Reads and checks world.yml"]:::inside
    end
    items["<b>items</b><br/>[Container: Java]<br/>Creates the finds, recognizes the passes and the shovel"]:::outside
    economy["<b>economy</b><br/>[Container: Java]<br/>The pocket money"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>world_players, world_notes")]:::outside

    player -- Reads --> note
    staff -- Writes --> note
    player -- Digs --> stash
    staff -- Buries --> stash
    stash -- Avoids the safe zones --> worldguard
    stash -- Uses --> items
    stash -- StashDugEvent --> plugin
    stash -- Noise of the digging --> plugin
    stash -- JDBC --> database
    stashSettings -- Configures --> stash
    player -- Opens --> envoy
    staff -- Places --> envoy
    envoy -- Uses --> items
    plugin -- Gives the levels --> envoy
    envoy -- JDBC --> database
    player -- Sits, listens --> ambience
    paper -- Asks before each action --> protection
    paper -- Gives the time --> ambience
    worldguard -- Announces the borders --> safezone
    safezone -- SafeZoneEnteredEvent --> respawn
    plugin -- Asks who is sheltered --> safezone
    plugin -- Gives the nation of a player --> respawn
    player -- Uses a reader --> door
    player -- Travels --> heliport
    door -- Uses --> items
    heliport -- Uses --> economy
    plugin -- Gives the levels, the fights and the infected players --> door
    plugin -- Gives the fights and the infected players --> heliport
    travelSettings -- Configures --> door
    travelSettings -- Configures --> heliport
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
