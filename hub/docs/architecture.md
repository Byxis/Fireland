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
        profiles["<b>ProfileMenu, SurvivorsMenu and ProfileCommand</b><br/>[Component: Paper, Brigadier]<br/>/profile, the survivors"]:::inside
        profileReader["<b>ProfileReader</b><br/>[Component: Java]<br/>Reads a survivor from each module"]:::inside
        sidebars["<b>Sidebars and SidebarCommand</b><br/>[Component: Paper]<br/>One board for each player, /sidebar"]:::inside
        reader["<b>SidebarReader</b><br/>[Component: Java]<br/>The values of a player"]:::inside
        restartCommand["<b>RestartCommand</b><br/>[Component: Brigadier]<br/>/frestart"]:::inside
        restart["<b>PlannedRestart</b><br/>[Component: Paper]<br/>Announcements, bars, restart"]:::inside
        countdown["<b>Countdown</b><br/>[Component: Java]<br/>What to announce and when, without Paper"]:::inside
        staffCommands["<b>Commands of the staff and ElytraBoost</b><br/>[Component: Brigadier, Paper]<br/>/n, /speedfly, /rename, /stack"]:::inside
        staffMode["<b>StaffMode, ModCommand and StaffModeListener</b><br/>[Component: Brigadier, Paper]<br/>/mod, who watches the game"]:::inside
        interruption["<b>Interruption</b><br/>[Component: Java]<br/>Ends the combat, the trip, the visit"]:::inside
        returns["<b>ReturnPoints and ReturnPlaces</b><br/>[Component: Paper]<br/>Where the moderator comes back to"]:::inside
        watches["<b>Watches and WatchListener</b><br/>[Component: Paper]<br/>Through whose eyes a moderator looks"]:::inside
        sheets["<b>PlayerListMenu and PlayerSheets</b><br/>[Component: Paper]<br/>List and sheets of the players"]:::inside
        playerReader["<b>PlayerReader</b><br/>[Component: Java]<br/>Reads the state of a player from each module"]:::inside
        awayInventory["<b>AwayInventory</b><br/>[Component: adventure-nbt]<br/>Reads the file of a player who is not connected"]:::inside
        awayChanges["<b>AwayChanges</b><br/>[Component: Java]<br/>What waits for a player who is not connected"]:::inside
        staffNames["<b>StaffNames and WatchBar</b><br/>[Component: Paper]<br/>Names above the heads, line above the hotbar"]:::inside
        staffTrace["<b>StaffTrace</b><br/>[Component: Java]<br/>What each moderator did"]:::inside
        hiddenStaff["<b>HiddenStaff</b><br/>[Component: Paper]<br/>Who sees whom"]:::inside
        buildMode["<b>BuildMode, BuildCommand, BuildNotes and BuildListener</b><br/>[Component: Brigadier, Paper]<br/>/build, who builds instead of playing"]:::inside
        aside["<b>InventoryAside</b><br/>[Component: Paper]<br/>The inventory that waits"]:::inside
        mapLock["<b>MapLock and MapCommand</b><br/>[Component: Brigadier, Paper]<br/>/map, closes the real map"]:::inside
        zoneEditor["<b>ZoneEditor, ZoneCommand and ZoneBar</b><br/>[Component: Brigadier, Paper]<br/>/build zone, the limits of the zones"]:::inside
        zoneMenu["<b>ZoneMenu, ZoneSheet and ZoneSketches</b><br/>[Component: Paper]<br/>The menu, and the tool that chooses the corners"]:::inside
        zoneBorders["<b>ZoneBorders and BorderPainter</b><br/>[Component: Paper]<br/>The borders that each builder sees"]:::inside
        zoneReview["<b>ZoneReview</b><br/>[Component: Java]<br/>Checks, submits, approves, refuses"]:::inside
        updates["<b>MapUpdates and UpdateFiles</b><br/>[Component: Java]<br/>/map publish, what the next start does"]:::inside
        updater["<b>MapUpdater, UpdateListener and WallListener</b><br/>[Component: Java, Paper]<br/>Changes the map at the start, keeps the players outside"]:::inside
        realMap["<b>RealMap and WorldCopy</b><br/>[Component: Paper, WorldEdit]<br/>Reads and writes a world, only what is different"]:::inside
        landmarks["<b>ZoneCheck, MapLandmarks and ChunkLandmarks</b><br/>[Component: Java, Paper]<br/>What an update must not break"]:::inside
        landmarkNames["<b>LandmarkNames</b><br/>[Component: Paper]<br/>Their names in the world of the builders"]:::inside
        loot["<b>LootCopy and LootLinks</b><br/>[Component: PhatLoots]<br/>The links of the loot chests"]:::inside
        zones["<b>MapZones and ZoneFiles</b><br/>[Component: Java]<br/>Every zone, in the folder map"]:::inside
        mapImport["<b>MapImport</b><br/>[Component: Java]<br/>Builds made outside the game"]:::inside
        zoneWorker["<b>ZoneWorker</b><br/>[Component: Paper, WorldEdit]<br/>Compares and copies, chunk by chunk"]:::inside
        editLocks["<b>WorldEditLock, AxiomLock and MapLockListener</b><br/>[Components: WorldEdit, Axiom, Paper]<br/>Refuse the changes"]:::inside
        statistics["<b>The fact listeners</b><br/>[Components: Paper]<br/>Turn events into facts"]:::inside
    end
    analytics["<b>analytics</b><br/>[Container: Java]<br/>Keeps the facts"]:::outside
    modules["<b>economy, faction, nest, progression, survival, world</b><br/>[Containers: Java]<br/>Money, bounties, rank and level, thirst, infection, stealth, stashes, menus"]:::outside
    auctions["<b>CrazyAuctions</b><br/>[External system]<br/>The auctions"]:::outside
    languages["<b>Languages</b> in core<br/>[Component: Java]<br/>The language of each reader"]:::outside
    editors["<b>WorldEdit and Axiom</b><br/>[External systems]<br/>The tools of the builders"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>hub_players, hub_away_items")]:::outside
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
    mainMenu -- Opens --> profiles
    player -- Types --> profiles
    profiles -- Reads the survivors --> profileReader
    profileReader -- Asks --> modules
    profiles -- Opens the menus --> modules
    mainMenu -- Types /ah for the player --> auctions
    modules -- Send events --> statistics
    staff -- Types --> staffMode
    staffMode -- Asks to stop everything --> interruption
    interruption -- Ends what the player does --> modules
    staffMode -- Writes on the player, reads --> returns
    staffMode -- Hides, shows --> hiddenStaff
    staff -- Clicks on a player --> watches
    watches -- Enters the mode --> staffMode
    watches -- Opens --> sheets
    sheets -- Goes to a player --> watches
    sheets -- Connected player --> playerReader
    sheets -- Player who left --> awayInventory
    sheets -- Item taken or given --> awayChanges
    sheets -- Records --> staffTrace
    staffMode -- Records --> staffTrace
    watches -- Records --> staffTrace
    staffTrace -- Record --> analytics
    staffNames -- Reads the players --> playerReader
    awayChanges -- Reads, saves with the world --> database
    staff -- Types --> buildMode
    buildMode -- Asks if the game needs the builder --> modules
    buildMode -- Writes on the player, reads --> returns
    buildMode -- Puts, gives back --> aside
    interruption -- Ends the build mode --> buildMode
    staff -- Opens, closes --> mapLock
    buildMode -- Leads to --> zoneEditor
    buildMode -- Opens --> zoneMenu
    zoneMenu -- Creates, resizes --> zoneEditor
    zoneMenu -- Submits, approves, refuses --> zoneReview
    zoneMenu -- Shows, hides --> zoneBorders
    zoneBorders -- Reads the limits --> zones
    zoneEditor -- Keeps the limits --> zones
    zoneEditor -- Submits --> zoneReview
    mapLock -- Leads to --> zoneReview
    zoneReview -- Changes the state --> zones
    zoneReview -- Asks to compare, to freeze --> zoneWorker
    zoneWorker -- Writes the approved zone --> zones
    zoneWorker -- Reads, writes the zones --> realMap
    zoneWorker -- Asks what would break --> landmarks
    updater -- Asks again at the start --> landmarks
    landmarks -- Reads the places --> modules
    landmarkNames -- Shows --> landmarks
    realMap -- Copies the links --> loot
    mapLock -- Leads to --> updates
    mapLock -- Leads to --> mapImport
    mapImport -- Creates a zone --> zones
    mapImport -- Pastes the file --> zoneWorker
    updates -- Takes the approved zones --> zones
    updater -- Reads what to do --> updates
    updater -- Saves, writes each zone --> realMap
    updater -- Takes out the published zones --> zones
    editors -- Ask before each change --> editLocks
    editLocks -- Ask if the map is closed --> mapLock
    statistics -- Record --> analytics
    sidebars -- Shows the lines that changed --> player
    sidebars -- Asks if it is hidden --> players
    sidebars -- Asks twice a second --> reader
    reader -- Reads --> modules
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
