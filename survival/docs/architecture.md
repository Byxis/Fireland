# Architecture of survival

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    legacy["<b>src</b><br/>[Container: Java]<br/>The plugin. Links the nests, the levels,<br/>the factions, the bunkers and the safe zones"]:::outside
    subgraph survival ["survival [Container]"]
        listener["<b>ThirstListener and ThirstTask</b><br/>[Component: Paper]<br/>Bottles, drinks, health, gauge"]:::inside
        rules["<b>ThirstRules</b><br/>[Component: Java]<br/>The rules, without Paper"]:::inside
        sprint["<b>SprintBlock</b><br/>[Component: Paper]<br/>No sprint speed when thirsty"]:::inside
        effects["<b>BodyEffect and BodyEffectListener</b><br/>[Component: Paper]<br/>Vanilla effects used as states"]:::inside
        equipment["<b>LampListener, LampTask, LampLights, Parachutes, CompassListener and RepairKitListener</b><br/>[Component: Paper]<br/>The special objects"]:::inside
        durability["<b>Durability</b><br/>[Component: Paper]<br/>What remains of an object"]:::inside
        backpackListener["<b>BackpackListener and BackpackCommand</b><br/>[Component: Paper]<br/>Opens a backpack, and decides where it can go"]:::inside
        backpacks["<b>Backpacks</b><br/>[Component: Paper]<br/>One open inventory for each number"]:::inside
        backpackRepository["<b>BackpackRepository</b><br/>[Component: JDBC]<br/>Saved with the world, off the main thread"]:::inside
        infected["<b>InfectionListener and InfectionTask</b><br/>[Component: Paper]<br/>Hits, deaths, effects"]:::inside
        infections["<b>Infections</b><br/>[Component: Java]<br/>Infects and heals"]:::inside
        infectionrules["<b>InfectionRules and ArmorProtection</b><br/>[Component: Java]<br/>The rules, without Paper"]:::inside
        hallucinations["<b>HallucinationTask, Footsteps and Phantoms</b><br/>[Component: Paper, ProtocolLib]<br/>What an infected player imagines"]:::inside
        remedies["<b>RemedyListener and Remedies</b><br/>[Component: Paper]<br/>Syringes, vaccine, serum"]:::inside
        masks["<b>MaskListener, MaskTask and SporeTask</b><br/>[Component: Paper]<br/>Masks, goggles, spores"]:::inside
        screen["<b>ScreenListener and ScreenEffects</b><br/>[Component: Paper]<br/>Smoke, blood and white veil on the screen"]:::inside
        vitals["<b>LowHealthTask, HealthListener and RedScreen</b><br/>[Component: Paper, ProtocolLib]<br/>Heartbeat, red edge, health on a click"]:::inside
        injury["<b>FallListener and InjuryTask</b><br/>[Component: Paper]<br/>Falls, slowness, screen"]:::inside
        morphine["<b>MorphineListener</b><br/>[Component: Paper]<br/>Heals oneself or a friend"]:::inside
        syringes["<b>SyringeListener</b><br/>[Component: Paper]<br/>The clicks with a syringe, on oneself or a friend"]:::inside
        injuries["<b>Injuries</b><br/>[Component: Java]<br/>Breaks and heals the legs"]:::inside
        injuryrules["<b>InjuryRules</b><br/>[Component: Java]<br/>The rules, without Paper"]:::inside
        command["<b>ThirstCommand and InfectionCommand</b><br/>[Component: Brigadier]<br/>/thirst and /infection"]:::inside
        repository["<b>ThirstRepository, InfectionRepository and BrokenLegRepository</b><br/>[Component: JDBC, sessions]<br/>Saved with the world"]:::inside
        stealthListener["<b>StealthListener</b><br/>[Component: Paper]<br/>Movements, meals, targets"]:::inside
        shots["<b>ShotListener and Noise</b><br/>[Component: Paper, WeaponMechanics]<br/>Shots and other noises that bring the monsters"]:::inside
        traces["<b>Traces</b><br/>[Component: Java]<br/>The last actions, in memory"]:::inside
        reader["<b>StealthReader</b><br/>[Component: Paper]<br/>The stealth of a player now"]:::inside
        seasons["<b>SeasonCommand and SeasonCalendar</b><br/>[Component: Brigadier, Paper]<br/>/season, saved in the main world"]:::inside
        stealthRules["<b>StealthRules</b><br/>[Component: Java]<br/>The rules, without a server"]:::inside
        fights["<b>FightListener and WeaponFightListener</b><br/>[Component: Paper, WeaponMechanics]<br/>Hits, deaths, departures"]:::inside
        firearms["<b>FirearmLimit</b><br/>[Component: Paper]<br/>Three firearms ready to shoot at most"]:::inside
        fightRules["<b>FightReferee and FightRules</b><br/>[Component: Java]<br/>Can two players fight?"]:::inside
        combats["<b>Combats and CombatTask</b><br/>[Component: Java, Paper]<br/>Who is in combat, in memory, and the bar"]:::inside
        armor["<b>ArmorListener</b><br/>[Component: Paper]<br/>Fire and Wither against the armor"]:::inside
    end
    items["<b>items</b><br/>[Container: Java]<br/>Every item, by its identifier"]:::outside
    mythicmobs["<b>MythicMobs</b><br/>[External system]<br/>The creatures"]:::outside
    weapons["<b>WeaponMechanics</b><br/>[External system]"]:::outside
    monsters["<b>Monsters</b><br/>[External system]<br/>Creatures that choose a target"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>survival_players, survival_backpacks")]:::outside

    player -- Drinks, fills, runs --> listener
    player -- Right clicks --> equipment
    player -- "Opens, moves items" --> backpackListener
    staff -- Types /backpack --> backpackListener
    backpackListener -- Asks --> backpacks
    backpackListener -- "Is it a chest of a bunker?" --> legacy
    backpacks -- Asks --> items
    backpacks -- Reads and saves --> backpackRepository
    backpackRepository -- JDBC --> database
    equipment -- Lights the lamps --> player
    equipment -- Wears and refills --> durability
    equipment -- Asks --> items
    equipment -- Repairs the weapons --> weapons
    equipment -- "Is it a nest? Who is in the faction?" --> legacy
    staff -- Types --> command
    listener -- Asks --> rules
    listener -- Shows the state --> effects
    sprint -- "Who is thirsty" --> repository
    sprint -- Takes the sprint speed --> player
    listener -- Dirty water infects --> infections
    player -- Hits, dies --> infected
    player -- Injects --> remedies
    player -- Wears, breathes --> masks
    infected -- Recognizes and spawns creatures --> mythicmobs
    infected -- Exposes, kills --> infections
    infected -- Reddens the screen --> vitals
    vitals -- Beats and reddens --> player
    vitals -- "Who is infected" --> infections
    hallucinations -- "Who is infected, and since when" --> infections
    hallucinations -- "Shows a creature, plays steps" --> player
    remedies -- Heals, infects --> infections
    masks -- Exposes to the spores --> infections
    remedies -- Recognizes the remedies --> items
    masks -- Recognizes the masks --> items
    masks -- "Who breathes spores" --> screen
    player -- "Is hurt, breathes" --> screen
    screen -- Shows an image, plays a sound --> player
    infections -- Asks --> infectionrules
    infections -- Shows the state --> effects
    infections -- Reads and changes --> repository
    legacy -- Reads the thirst, the infection and the stealth --> survival
    player -- Falls, dies --> injury
    player -- Injects --> morphine
    injury -- "Is it a nest?" --> legacy
    injury -- Asks --> injuryrules
    injury -- "Breaks, heals, asks who suffers" --> injuries
    injury -- Shows the state --> effects
    morphine -- Heals --> injuries
    morphine -- Recognizes the morphine --> items
    injuries -- Shows the state --> effects
    injuries -- Reads and changes --> repository
    command -- Changes --> repository
    command -- Infects, heals --> infections
    listener -- Reads and changes --> repository
    repository -- JDBC --> database
    player -- "Hits, dies, leaves" --> fights
    player -- Burns, withers --> armor
    fightRules -- "Describe these two players" --> legacy
    player -- Takes a firearm --> firearms
    firearms -- Recognizes --> items
    fights -- Asks --> fightRules
    fights -- Starts and ends --> combats
    combats -- Shows the time left --> player
    legacy -- "Who is in combat" --> combats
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
    remedies -- Is a --> syringes
    morphine -- Is a --> syringes

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
