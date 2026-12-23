# Architecture of survival

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).
Only the parts already moved here are drawn.

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    legacy["<b>src</b><br/>[Container: Java]<br/>Infection and sidebar, not moved yet. Knows the chests of a bunker"]:::outside
    subgraph survival ["survival [Container]"]
        listener["<b>ThirstListener and ThirstTask</b><br/>[Component: Paper]<br/>Bottles, drinks, health, gauge"]:::inside
        rules["<b>ThirstRules</b><br/>[Component: Java]<br/>The rules, without Paper"]:::inside
        sprint["<b>SprintBlock</b><br/>[Component: Paper]<br/>No sprint when thirsty"]:::inside
        effects["<b>BodyEffect and BodyEffectListener</b><br/>[Component: Paper]<br/>Vanilla effects used as states"]:::inside
        backpackListener["<b>BackpackListener and BackpackCommand</b><br/>[Component: Paper]<br/>Opens a backpack, and decides where it can go"]:::inside
        backpacks["<b>Backpacks</b><br/>[Component: Paper]<br/>One open inventory for each number"]:::inside
        backpackRepository["<b>BackpackRepository</b><br/>[Component: JDBC]<br/>Saved with the world, off the main thread"]:::inside
        command["<b>ThirstCommand</b><br/>[Component: Brigadier]<br/>/thirst"]:::inside
        repository["<b>ThirstRepository</b><br/>[Component: JDBC, sessions]<br/>Saved with the world"]:::inside
    end
    database[("<b>MariaDB</b><br/>[External system]<br/>survival_players, survival_backpacks")]:::outside
    items["<b>items</b><br/>[Container: Java]<br/>Recognizes the backpacks"]:::outside

    player -- Drinks, fills, runs --> listener
    player -- "Opens, moves items" --> backpackListener
    staff -- Types /backpack --> backpackListener
    backpackListener -- Asks --> backpacks
    backpackListener -- "Is it a chest of a bunker?" --> legacy
    backpacks -- Asks --> items
    backpacks -- Reads and saves --> backpackRepository
    backpackRepository -- JDBC --> database
    staff -- Types --> command
    listener -- Asks --> rules
    listener -- Shows the state --> effects
    sprint -- "Who is thirsty" --> repository
    sprint -- Shows a low hunger --> player
    listener -- Dirty water infects --> legacy
    legacy -- Reads the thirst --> survival
    command -- Changes --> repository
    listener -- Reads and changes --> repository
    repository -- JDBC --> database

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
