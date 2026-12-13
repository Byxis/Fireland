# Architecture of core

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

```mermaid
flowchart TD
    modules["<b>Other modules</b><br/>[Container: Java]<br/>Game rules"]:::outside
    subgraph core ["core [Container]"]
        command["<b>command</b><br/>[Component: Brigadier]<br/>Registers the commands"]:::inside
        message["<b>message</b><br/>[Component: MiniMessage]<br/>Texts in French and English"]:::inside
        player["<b>player</b><br/>[Component: Java]<br/>Every player who joined once"]:::inside
        persistence["<b>persistence</b><br/>[Component: HikariCP]<br/>Connection pool and SQL scripts"]:::inside
    end
    paper["<b>Paper</b><br/>[External system]<br/>Minecraft server"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>players, items, schema_migrations")]:::outside

    modules -- Declare commands --> command
    modules -- Send texts --> message
    modules -- Find a player --> player
    modules -- Read and write --> persistence
    command -- Registers --> paper
    player -- Uses --> persistence
    persistence -- JDBC --> database

    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```

## When a player joins

```mermaid
sequenceDiagram
    participant Paper
    participant Listener as PlayerDirectoryListener
    participant Directory as PlayerDirectory
    participant Repository as PlayerRepository
    participant MariaDB

    Paper->>Listener: AsyncPlayerPreLoginEvent, off the main thread
    Listener->>Directory: register(uuid, name)
    opt New player or new name
        Directory->>Repository: save(player)
        Repository->>MariaDB: INSERT ... ON DUPLICATE KEY UPDATE
    end
    Directory-->>Listener: in memory
    Listener-->>Paper: the player enters the world
```

If the database fails, the error is logged and the player still enters.
