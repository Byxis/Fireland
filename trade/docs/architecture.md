# Architecture of trade

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).
Only the parts already moved here are drawn.

```mermaid
flowchart TD
    staff(["<b>Staff</b><br/>[Person]"]):::person
    shop["<b>player.shop</b><br/>[Component: Java]<br/>The shops, still in src"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>Skins on sale and next rotation")]:::outside
    subgraph trade ["trade [Container]"]
        command["<b>SkinCommand</b><br/>[Component: Brigadier]<br/>/skins"]:::inside
        menu["<b>SkinMenu</b><br/>[Component: Paper]<br/>Skins on sale and next rotation"]:::inside
        date["<b>RotationDate</b><br/>[Component: Java]<br/>Which dates are allowed, without Paper"]:::inside
        module["<b>TradeModule</b><br/>[Component: Paper]<br/>Starts the rotation at its date"]:::inside
        repository["<b>SkinRepository</b><br/>[Component: JDBC]<br/>Each change in one transaction"]:::inside
    end

    staff -- Types --> command
    command -- Opens --> menu
    menu -- Asks for a date --> date
    menu -- Reads and changes --> repository
    module -- Asks every 10 seconds --> repository
    repository -- JDBC --> database
    shop -- Reads the skins on sale --> database

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
