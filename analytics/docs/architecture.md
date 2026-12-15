# Architecture of analytics

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

```mermaid
flowchart TD
    admin(["<b>Administrator</b><br/>[Person]"]):::person
    game["<b>Paper, PhatLoots, MythicMobs and WeaponMechanics</b><br/>[External systems]<br/>Deaths, sessions, loots, creatures and hits"]:::outside
    modules["<b>Other modules</b><br/>[Container: Java]<br/>Money, essaims, purchases"]:::outside
    subgraph analytics ["analytics [Container]"]
        listener["<b>listener</b><br/>[Component: Paper events]<br/>Turns an event into a fact"]:::inside
        command["<b>command</b><br/>[Component: Brigadier]<br/>/stats and its subcommands"]:::inside
        fact["<b>fact</b><br/>[Component: JDBC]<br/>Keeps, writes, ranks and deletes the facts"]:::inside
        map["<b>map</b><br/>[Component: Java 2D]<br/>Scans the world, draws the heatmaps"]:::inside
    end
    database[("<b>MariaDB</b><br/>[External system]<br/>analytics_facts")]:::outside
    files[("<b>Plugin folder</b><br/>[Files]<br/>Maps and heatmaps")]:::outside

    game -- Announce --> listener
    listener -- Records --> fact
    modules -- Record --> fact
    admin -- Types --> command
    command -- Reads --> fact
    command -- Draws with --> map
    fact -- Reads and writes --> database
    map -- Writes images --> files

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```

## From a death to the database

```mermaid
sequenceDiagram
    participant Paper
    participant Listener as DeathListener
    participant Facts as PlayerFacts
    participant Recorder as FactRecorder
    participant Repository as FactRepository

    Paper->>Listener: PlayerDeathEvent
    Listener->>Facts: record(DEATH, victim, cause)
    Facts->>Recorder: the fact, with its place, date and version
    Note over Recorder: kept in memory
    loop Every five minutes, off the main thread
        Recorder->>Repository: insertAll(waiting facts)
        alt the database does not answer
            Repository-->>Recorder: RepositoryException
            Note over Recorder: kept for the next time, at most 50,000
        end
    end
```

When the server stops, the last facts are written before the database closes.
