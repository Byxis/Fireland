# Architecture of economy

The C4 component diagram. The context and the other modules are in the [general architecture](../../docs/architecture.md).

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::person
    staff(["<b>Staff</b><br/>[Person]"]):::person
    modules["<b>Other modules</b><br/>[Container: Java]<br/>Shops, quests, factions"]:::outside
    listeners["<b>Listeners of the plugin</b><br/>[Container: Java]<br/>Statistics"]:::outside
    subgraph economy ["economy [Container]"]
        command["<b>command</b><br/>[Component: Brigadier]<br/>/balance, /baltop, /pay, /eco, /tokens, /invoices, /bank, /booster"]:::inside
        wallet["<b>wallet</b><br/>[Component: JDBC, Vault]<br/>Pocket money, and what a death costs"]:::inside
        token["<b>token</b><br/>[Component: JDBC]<br/>Payments, gifts, invoices and the copy of the old ones"]:::inside
        bank["<b>bank</b><br/>[Component: JDBC, sessions]<br/>Money, levels and chests"]:::inside
        booster["<b>booster</b><br/>[Component: JDBC]<br/>The line of boosters and their effects"]:::inside
        unlock["<b>unlock</b><br/>[Component: JDBC]<br/>Permissions sold for tokens, such as a skin"]:::inside
        task["<b>task</b><br/>[Component: Java]<br/>Asks the database off the main thread, answers on it"]:::inside
    end
    vault["<b>Vault</b><br/>[External system]<br/>Gives the pocket money to the other plugins"]:::outside
    phatloots["<b>PhatLoots</b><br/>[External system]<br/>Loots"]:::outside
    database[("<b>MariaDB</b><br/>[External system]<br/>economy_*")]:::outside

    player -- Types --> command
    staff -- Types --> command
    command -- Uses --> wallet
    command -- Uses --> token
    command -- Uses --> bank
    command -- Uses --> booster
    modules -- Pay and give --> wallet
    modules -- Pay and give --> token
    modules -- Read the bonus --> booster
    bank -- Moves money --> wallet
    booster -- Sold by --> token
    modules -- Sell a skin --> unlock
    unlock -- Sold by --> token
    unlock -- Runs on --> task
    unlock -- Reads and writes --> database
    booster -- Gives money --> wallet
    booster -- Improves --> phatloots
    token -- Runs on --> task
    bank -- Runs on --> task
    booster -- Runs on --> task
    wallet -- Provides the economy --> vault
    wallet -- Runs on --> task
    wallet -- Reads and writes --> database
    token -- Reads and writes --> database
    bank -- Reads and writes --> database
    booster -- Reads and writes --> database
    economy -. Publishes events .-> listeners

    classDef person fill:#08427b,stroke:#052e56,color:#fff
    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```

`EconomyModule` creates these parts and gives them to the plugin. It is the only class that knows all of them.

## Buying a booster

```mermaid
sequenceDiagram
    participant Menu as BoosterMenu
    participant Cashier as TokenCashier
    participant Tokens
    participant Database as MariaDB
    participant Boosters

    Menu->>Cashier: charge(player, 300 tokens)
    Note over Cashier: the other clicks are ignored
    Cashier->>Tokens: pay
    Tokens->>Database: take 300 if the balance allows it, write the invoice
    alt paid
        Tokens-->>Cashier: invoice 334
        Cashier-->>Menu: deliver
        Menu->>Boosters: add to the line
        Boosters->>Database: store the booster
        alt the database does not answer
            Boosters->>Tokens: refund invoice 334
        end
    else not enough, or no answer
        Tokens-->>Cashier: refused
        Cashier-->>Menu: nothing is delivered
    end
```

## Selling a permission

A permission is stored by LuckPerms and its payment by MariaDB, so they can never be one transaction. `Unlocks` writes what is
bought in `economy_unlocks` before the payment, and removes it once LuckPerms has stored the permission. After a crash between
the two, the next start gives what was paid. Giving a permission twice changes nothing, so nobody loses or wins anything.

## When the database does not answer

| What | What happens |
|---|---|
| A payment | Refused, and the player is told |
| A gift, a chest or a booster | Kept in memory and tried again every minute |
| The balance to show | Shown as unknown, and read again every minute |
| The server crashes between a payment and its booster | The tokens are given back at the next start |
| The server stops | One last try, then the log tells what is lost |
