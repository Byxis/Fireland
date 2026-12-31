# Architecture of trade

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    plugin["<b>Plugin</b><br/>[Container: Java]<br/>Levels, nations, permissions, quests"]:::outside
    economy["<b>economy</b><br/>[Container: Java]<br/>Money, tokens, unlocks"]:::outside
    items["<b>items</b><br/>[Container: Java]<br/>ItemCatalog"]:::outside
    weapons["<b>WeaponMechanics</b><br/>[External system]<br/>Weapons and their wear"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>Crafts, recipes, skins on sale")]:::outside
    subgraph trade ["trade [Container]"]
        module["<b>TradeModule</b><br/>[Component: Paper]<br/>Reads the files, links the parts"]:::inside
        shopMenu["<b>ShopCommand, ShopMenu</b><br/>[Component: Paper]<br/>/shop and its drawn menu"]:::inside
        shops["<b>Shops</b><br/>[Component: Java]<br/>Prices, purchases, sales"]:::inside
        workshopMenu["<b>WorkshopCommand, WorkshopMenu</b><br/>[Component: Paper]<br/>/workshop, the bench and the recipes"]:::inside
        workshop["<b>Workshop</b><br/>[Component: Java]<br/>Crafts, learning, break"]:::inside
        repairs["<b>RepairMenu, WeaponRepairs</b><br/>[Component: Paper]<br/>Repairs one weapon for scraps"]:::inside
        recycling["<b>RecyclingMenu, Recycler</b><br/>[Component: Paper]<br/>Turns items into materials"]:::inside
        skins["<b>SkinCommand, SkinMenu, SkinRepository</b><br/>[Component: JDBC]<br/>Skins on sale and next rotation"]:::inside
        benches["<b>WorkbenchRepository</b><br/>[Component: JDBC]<br/>Saved with the world"]:::inside
    end

    player -- Clicks --> shopMenu
    player -- Clicks --> workshopMenu
    staff -- Types --> skins
    shopMenu -- Buys and sells --> shops
    workshopMenu -- Starts and takes --> workshop
    workshopMenu -- Opens --> recycling
    workshopMenu -- Opens --> repairs
    repairs -- Recognizes --> items
    repairs -- Sets the wear of --> weapons
    shops -- Pays, unlocks --> economy
    workshop -- Speeds up with tokens --> economy
    shops -- Creates and recognizes --> items
    workshop -- Creates and recognizes --> items
    recycling -- Creates and recognizes --> items
    shops -- Asks levels and nations --> plugin
    shops -- Publishes ItemBoughtEvent, ItemSoldEvent --> plugin
    workshop -- Publishes ItemCraftedEvent, RecipeLearnedEvent --> plugin
    module -- Puts the skins on sale every 10 seconds --> shops
    module -- Starts the rotation --> skins
    workshop -- Session --> benches
    benches -- JDBC --> database
    skins -- JDBC --> database

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
