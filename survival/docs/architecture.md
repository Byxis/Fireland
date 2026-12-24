# Architecture of survival

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).
Only the parts already moved here are drawn.

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    legacy["<b>src</b><br/>[Container: Java]<br/>Sidebar, red screen, other parts. Links the nests and the factions"]:::outside
    subgraph survival ["survival [Container]"]
        listener["<b>ThirstListener and ThirstTask</b><br/>[Component: Paper]<br/>Bottles, drinks, health, gauge"]:::inside
        rules["<b>ThirstRules</b><br/>[Component: Java]<br/>The rules, without Paper"]:::inside
        sprint["<b>SprintBlock</b><br/>[Component: Paper]<br/>No sprint when thirsty"]:::inside
        effects["<b>BodyEffect and BodyEffectListener</b><br/>[Component: Paper]<br/>Vanilla effects used as states"]:::inside
        equipment["<b>LampListener, LampTask, Parachutes and CompassListener</b><br/>[Component: Paper]<br/>The special objects"]:::inside
        durability["<b>Durability</b><br/>[Component: Paper]<br/>What remains of an object"]:::inside
        infected["<b>InfectionListener and InfectionTask</b><br/>[Component: Paper]<br/>Hits, deaths, effects"]:::inside
        infections["<b>Infections</b><br/>[Component: Java]<br/>Infects and heals"]:::inside
        infectionrules["<b>InfectionRules and ArmorProtection</b><br/>[Component: Java]<br/>The rules, without Paper"]:::inside
        remedies["<b>RemedyListener and Remedies</b><br/>[Component: Paper]<br/>Syringes, vaccine, serum"]:::inside
        masks["<b>MaskListener, MaskTask and SporeTask</b><br/>[Component: Paper]<br/>Masks, goggles, spores"]:::inside
        command["<b>ThirstCommand and InfectionCommand</b><br/>[Component: Brigadier]<br/>/thirst and /infection"]:::inside
        repository["<b>ThirstRepository and InfectionRepository</b><br/>[Component: JDBC, sessions]<br/>Saved with the world"]:::inside
    end
    items["<b>items</b><br/>[Container: Java]<br/>Every item, by its identifier"]:::outside
    mythicmobs["<b>MythicMobs</b><br/>[External system]<br/>The creatures"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>survival_players")]:::outside

    player -- Drinks, fills, runs --> listener
    player -- Right clicks --> equipment
    equipment -- Wears and refills --> durability
    equipment -- Asks --> items
    equipment -- "Is it a nest? Who is in the faction?" --> legacy
    staff -- Types --> command
    listener -- Asks --> rules
    listener -- Shows the state --> effects
    sprint -- "Who is thirsty" --> repository
    sprint -- Shows a low hunger --> player
    listener -- Dirty water infects --> infections
    player -- Hits, dies --> infected
    player -- Injects --> remedies
    player -- Wears, breathes --> masks
    infected -- Recognizes and spawns creatures --> mythicmobs
    infected -- Exposes, kills --> infections
    remedies -- Heals, infects --> infections
    masks -- Exposes to the spores --> infections
    remedies -- Recognizes the remedies --> items
    masks -- Recognizes the masks --> items
    infections -- Asks --> infectionrules
    infections -- Shows the state --> effects
    infections -- Reads and changes --> repository
    legacy -- Reads the thirst and the infection --> survival
    command -- Changes --> repository
    command -- Infects, heals --> infections
    listener -- Reads and changes --> repository
    repository -- JDBC --> database

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
