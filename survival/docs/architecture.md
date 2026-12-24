# Architecture of survival

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).
Only the parts already moved here are drawn.

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    legacy["<b>src</b><br/>[Container: Java]<br/>Infection and sidebar, not moved yet.<br/>Links the levels, factions and safe zones"]:::outside
    subgraph survival ["survival [Container]"]
        listener["<b>ThirstListener and ThirstTask</b><br/>[Component: Paper]<br/>Bottles, drinks, health, gauge"]:::inside
        rules["<b>ThirstRules</b><br/>[Component: Java]<br/>The rules, without Paper"]:::inside
        sprint["<b>SprintBlock</b><br/>[Component: Paper]<br/>No sprint when thirsty"]:::inside
        effects["<b>BodyEffect and BodyEffectListener</b><br/>[Component: Paper]<br/>Vanilla effects used as states"]:::inside
        command["<b>ThirstCommand</b><br/>[Component: Brigadier]<br/>/thirst"]:::inside
        repository["<b>ThirstRepository</b><br/>[Component: JDBC, sessions]<br/>Saved with the world"]:::inside
        fights["<b>FightListener and WeaponFightListener</b><br/>[Component: Paper, WeaponMechanics]<br/>Hits, deaths, departures"]:::inside
        fightRules["<b>FightReferee and FightRules</b><br/>[Component: Java]<br/>Can two players fight?"]:::inside
        combats["<b>Combats and CombatTask</b><br/>[Component: Java, Paper]<br/>Who is in combat, in memory, and the bar"]:::inside
        armor["<b>ArmorListener</b><br/>[Component: Paper]<br/>Fire and Wither against the armor"]:::inside
    end
    database[("<b>MariaDB</b><br/>[External system]<br/>survival_players")]:::outside

    player -- Drinks, fills, runs --> listener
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
    player -- "Hits, dies, leaves" --> fights
    player -- Burns, withers --> armor
    fightRules -- "Describe these two players" --> legacy
    fights -- Asks --> fightRules
    fights -- Starts and ends --> combats
    combats -- Shows the time left --> player
    legacy -- "Who is in combat" --> combats

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
