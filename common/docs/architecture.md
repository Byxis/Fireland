# Architecture of common

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

```mermaid
flowchart TD
    modules["<b>economy, progression and survival</b><br/>[Containers: Java]<br/>The commands and the texts of the game"]:::outside
    subgraph common ["common [Container]"]
        support["<b>CommandSupport</b><br/>[Component: Brigadier]<br/>The player named in a command, the permissions"]:::inside
        placeholders["<b>Placeholders</b><br/>[Component: MiniMessage]<br/>A number or an amount of money in a text"]:::inside
    end
    core["<b>core</b><br/>[Container: Java]<br/>Messages, permissions, known players"]:::outside

    modules -- Declare their commands with --> support
    modules -- Fill their texts with --> placeholders
    support -- Finds players and sends texts with --> core

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```

The module has no RFC and no ADR of its own: each helper is described by the module that needed it first.
