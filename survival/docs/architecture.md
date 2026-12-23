# Architecture of survival

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).
Only the parts already moved here are drawn.

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    legacy["<b>src</b><br/>[Container: Java]<br/>Infection and sidebar, not moved yet"]:::outside
    subgraph survival ["survival [Container]"]
        listener["<b>ThirstListener and ThirstTask</b><br/>[Component: Paper]<br/>Bottles, drinks, health, gauge"]:::inside
        rules["<b>ThirstRules</b><br/>[Component: Java]<br/>The rules, without Paper"]:::inside
        sprint["<b>SprintBlock</b><br/>[Component: Paper]<br/>No sprint when thirsty"]:::inside
        effects["<b>BodyEffect and BodyEffectListener</b><br/>[Component: Paper]<br/>Vanilla effects used as states"]:::inside
        command["<b>ThirstCommand</b><br/>[Component: Brigadier]<br/>/thirst"]:::inside
        repository["<b>ThirstRepository</b><br/>[Component: JDBC, sessions]<br/>Saved with the world"]:::inside
        stealthListener["<b>StealthListener</b><br/>[Component: Paper]<br/>Movements, meals, targets"]:::inside
        shots["<b>ShotListener and ShotNoise</b><br/>[Component: Paper, WeaponMechanics]<br/>Shots that bring the monsters"]:::inside
        traces["<b>Traces</b><br/>[Component: Java]<br/>The last actions, in memory"]:::inside
        reader["<b>StealthReader</b><br/>[Component: Paper]<br/>The stealth of a player now"]:::inside
        seasons["<b>SeasonCommand and SeasonCalendar</b><br/>[Component: Brigadier, Paper]<br/>/season, saved in the main world"]:::inside
        stealthRules["<b>StealthRules</b><br/>[Component: Java]<br/>The rules, without a server"]:::inside
    end
    items["<b>items</b><br/>[Container: Java]<br/>Recognizes the camouflage and the firearms"]:::outside
    weapons["<b>WeaponMechanics</b><br/>[External system]"]:::outside
    monsters["<b>Monsters</b><br/>[External system]<br/>Paper and MythicMobs"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>survival_players")]:::outside

    player -- Drinks, fills, runs --> listener
    staff -- Types --> command
    listener -- Asks --> rules
    listener -- Shows the state --> effects
    sprint -- "Who is thirsty" --> repository
    sprint -- Shows a low hunger --> player
    listener -- Dirty water infects --> legacy
    legacy -- Reads the thirst and the stealth --> survival
    command -- Changes --> repository
    listener -- Reads and changes --> repository
    repository -- JDBC --> database
    player -- Moves, eats --> stealthListener
    monsters -- Choose a target --> stealthListener
    weapons -- A shot --> shots
    stealthListener -- Leaves --> traces
    shots -- Leaves --> traces
    shots -- Brings --> monsters
    shots -- Asks the noise --> stealthRules
    shots -- Recognizes --> items
    stealthListener -- Asks --> reader
    reader -- Reads --> traces
    reader -- "Which season" --> seasons
    staff -- Types --> seasons
    reader -- Asks --> stealthRules
    reader -- Recognizes --> items

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
