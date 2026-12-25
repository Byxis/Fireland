# Architecture of nest

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    map["<b>Map</b><br/>[External system]<br/>Command blocks of the world of the nests"]:::outside
    plugin["<b>plugin</b><br/>[Container: Java]<br/>Gives the faction, the level, the fights, the blood moon"]:::outside
    subgraph nest ["nest [Container]"]
        listeners["<b>Listeners</b><br/>[Component: Paper]<br/>Frames, keys, chests, deaths and departures"]:::inside
        menus["<b>Menus</b><br/>[Component: Paper]<br/>Group, invitations, difficulty, list of the nests"]:::inside
        command["<b>NestCommand</b><br/>[Component: Brigadier]<br/>/essaim"]:::inside
        doorway["<b>Doorway</b><br/>[Component: Paper]<br/>The ways in, with EntryRules and Invitations"]:::inside
        expeditions["<b>ExpeditionService</b><br/>[Component: Paper]<br/>Starts, finishes and stops each expedition"]:::inside
        waves["<b>WaveSpawner</b><br/>[Component: Java]<br/>The running waves"]:::inside
        rewards["<b>Rewards</b><br/>[Component: Java]<br/>Tokens, experience, trophy and pet"]:::inside
        nests["<b>Nests and NestEditor</b><br/>[Component: Java]<br/>One file for each nest"]:::inside
    end
    mythic["<b>MythicMobs</b><br/>[External system]<br/>The monsters"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>nest_completions")]:::outside

    player -- Clicks --> listeners
    player -- Clicks --> menus
    staff -- Types --> command
    map -- Runs --> command
    listeners -- Enter --> doorway
    listeners -- Leave --> expeditions
    menus -- Invite --> doorway
    menus -- Start and leave --> expeditions
    command -- Finish and close --> expeditions
    command -- Starts and stops --> waves
    command -- Changes --> nests
    doorway -- Asks --> plugin
    doorway -- Opens a group --> expeditions
    expeditions -- "Blocks of redstone" --> map
    expeditions -- Stops --> waves
    expeditions -- After a success --> rewards
    waves -- Makes appear --> mythic
    waves -- Runs the actions --> command
    rewards -- JDBC, with the world --> database

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
