# Architecture of common

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

```mermaid
flowchart TD
    modules["<b>economy, faction, progression, survival and world</b><br/>[Containers: Java]<br/>The commands and the texts of the game"]:::outside
    subgraph common ["common [Container]"]
        support["<b>CommandSupport</b><br/>[Component: Brigadier]<br/>The player named in a command, the permissions"]:::inside
        placeholders["<b>Placeholders</b><br/>[Component: MiniMessage]<br/>A number or an amount of money in a text"]:::inside
        files["<b>FileSection</b><br/>[Component: Bukkit configuration]<br/>A configuration file whose values are checked"]:::inside
        worker["<b>DatabaseWorker</b><br/>[Component: Java thread]<br/>The thread that uses the database for one module"]:::inside
        background["<b>Background</b><br/>[Component: Java]<br/>Runs a task on this thread, answers on the main one"]:::inside
        travels["<b>Travels</b><br/>[Component: Bukkit scheduler]<br/>The teleports that ask to wait without moving"]:::inside
        protections["<b>Protections</b><br/>[Component: Bukkit listener]<br/>The players that nothing can hurt for a moment"]:::inside
        places["<b>Place and BlockPlace</b><br/>[Component: Java]<br/>A place that can be saved, in a world that may not be loaded"]:::inside
        time["<b>PlayerTime</b><br/>[Component: Java]<br/>The time zone of the players"]:::inside
        dialogs["<b>DialogClick</b><br/>[Component: Paper]<br/>The button of a window that works once"]:::inside
    end
    core["<b>core</b><br/>[Container: Java]<br/>Messages, permissions, known players"]:::outside

    modules -- Declare their commands with --> support
    modules -- Fill their texts with --> placeholders
    modules -- Read their files with --> files
    modules -- Start and stop --> worker
    modules -- Ask the database through --> background
    modules -- Teleport players with --> travels
    modules -- Protect players with --> protections
    modules -- Remember places with --> places
    modules -- Tell the hour with --> time
    modules -- Create their windows with --> dialogs
    worker -- Creates --> background
    support -- Finds players and sends texts with --> core
    travels -- Sends texts with --> core
    protections -- Sends texts with --> core

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```

The module has no RFC and no ADR of its own: each helper is described by the module that needed it first.
