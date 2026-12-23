# Architecture of hub

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).
Only the parts already moved here are drawn.

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    paper["<b>Paper</b><br/>[External system]<br/>Restarts with its own script"]:::outside
    subgraph hub ["hub [Container]"]
        welcomeListener["<b>WelcomeListener and WelcomeDialogs</b><br/>[Component: Paper]<br/>Shows the windows, waits for the clicks"]:::inside
        welcome["<b>Welcome</b><br/>[Component: Java]<br/>The next question, without Paper"]:::inside
        welcomeCommands["<b>RulesCommand and AgeCommand</b><br/>[Component: Brigadier]<br/>/rules, /age"]:::inside
        languageCommand["<b>LanguageCommand</b><br/>[Component: Brigadier]<br/>/language"]:::inside
        players["<b>HubPlayerRepository</b><br/>[Component: JDBC, sessions]<br/>The answers of the players"]:::inside
        mentionListener["<b>MentionListener</b><br/>[Component: Paper]<br/>Colors the names, plays the note"]:::inside
        mentions["<b>Mentions</b><br/>[Component: Java]<br/>Finds the names, without Paper"]:::inside
        hubCommand["<b>HubCommand</b><br/>[Component: Brigadier]<br/>/hub"]:::inside
        mainMenu["<b>MainMenu</b><br/>[Component: Paper]<br/>Leads to the menus of the modules"]:::inside
        sidebars["<b>Sidebars and SidebarCommand</b><br/>[Component: Paper]<br/>One board for each player, /sidebar"]:::inside
        reader["<b>SidebarReader</b><br/>[Component: Java]<br/>The values of a player"]:::inside
        restartCommand["<b>RestartCommand</b><br/>[Component: Brigadier]<br/>/frestart"]:::inside
        restart["<b>PlannedRestart</b><br/>[Component: Paper]<br/>Announcements, bars, restart"]:::inside
        countdown["<b>Countdown</b><br/>[Component: Java]<br/>What to announce and when, without Paper"]:::inside
        staffCommands["<b>Commands of the staff and ElytraBoost</b><br/>[Component: Brigadier, Paper]<br/>/n, /speedfly, /rename, /stack"]:::inside
        statistics["<b>EconomyFactListener, ProgressionFactListener</b><br/>[Components: Paper]<br/>Turn events into facts"]:::inside
    end
    analytics["<b>analytics</b><br/>[Container: Java]<br/>Keeps the facts"]:::outside
    modules["<b>economy, progression, survival</b><br/>[Containers: Java]<br/>Money, rank and level, thirst, menus"]:::outside
    oldMenus["<b>OldMenus</b> in src<br/>[Component: Java]<br/>Nests, bounties, faction"]:::outside
    auctions["<b>CrazyAuctions</b><br/>[External system]<br/>The auctions"]:::outside
    legacy["<b>LegacyStatus</b> in src<br/>[Component: Java]<br/>Infection, stealth, bounties"]:::outside
    languages["<b>Languages</b> in core<br/>[Component: Java]<br/>The language of each reader"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>hub_players")]:::outside
    items["<b>items</b><br/>[Container: Java]<br/>Every item, by its identifier"]:::outside

    player -- Connects, answers --> welcomeListener
    welcomeListener -- Asks what is missing --> welcome
    welcome -- Reads, writes each answer --> players
    player -- Reads the rules --> welcomeCommands
    staff -- Unblocks a player --> welcomeCommands
    welcomeCommands -- Forgets the age --> players
    player -- Types --> languageCommand
    languageCommand -- Changes --> players
    languages -- Asks the choice --> players
    players -- JDBC --> database
    player -- Writes in the chat --> mentionListener
    mentionListener -- Asks --> mentions
    staff -- Types --> hubCommand
    hubCommand -- Opens --> mainMenu
    player -- Clicks --> mainMenu
    mainMenu -- Opens the menus --> modules
    mainMenu -- Opens the menus --> oldMenus
    mainMenu -- Types /ah for the player --> auctions
    modules -- Send events --> statistics
    statistics -- Record --> analytics
    sidebars -- Shows the lines that changed --> player
    sidebars -- Asks if it is hidden --> players
    sidebars -- Asks twice a second --> reader
    reader -- Reads --> modules
    reader -- Reads --> legacy
    staff -- Types --> restartCommand
    staff -- Types, glides --> staffCommands
    staffCommands -- Original name of an item --> items
    restartCommand -- Plans or cancels --> restart
    restart -- Asks every second --> countdown
    restart -- Informs, then disconnects --> player
    restart -- Asks to restart --> paper

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
