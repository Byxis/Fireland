# Architecture of items

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

```mermaid
flowchart TD
    admin(["<b>Administrator</b><br/>[Person]"]):::person
    modules["<b>Other modules</b><br/>[Container: Java]<br/>Shops, remedies, rewards"]:::outside
    subgraph items ["items [Container]"]
        command["<b>ItemsCommand</b><br/>[Component: Brigadier]<br/>Gives any item to a player"]:::inside
        loot["<b>loot</b><br/>[Component: Brigadier]<br/>Converts the old items of PhatLoots,<br/>saves the looted chests with the players"]:::inside
        catalog["<b>ItemCatalog</b><br/>[Component: Java]<br/>Creates and recognizes every item"]:::inside
        custom["<b>CustomItemProvider</b><br/>[Component: Paper API]<br/>Plans, passes, snow camouflage"]:::inside
        weapon["<b>WeaponItemProvider</b><br/>[Component: Java]<br/>Weapons, ammunition, remedies, armor"]:::inside
    end
    phatloots["<b>PhatLoots</b><br/>[External system]<br/>Loot tables"]:::outside
    file[("<b>items.yml</b><br/>[File]<br/>Identifiers and categories")]:::outside
    mechanics["<b>WeaponMechanics</b><br/>[External system]<br/>Describes its items"]:::outside

    admin -- Types --> command
    admin -- Types --> loot
    command -- Creates items with --> catalog
    modules -- Create and recognize items --> catalog
    loot -- Finds the new item --> catalog
    loot -- Replaces the items, saves the looted chests --> phatloots
    catalog -- Asks --> custom
    catalog -- Asks --> weapon
    custom -- Reads --> file
    weapon -- Reads --> file
    weapon -- Creates with --> mechanics

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
