# RFC 0001: the economy module

- Status: accepted
- Date: 2026-12-13

## Goal

One module holds everything a player can own or spend. The rules are the ones decided in the features document. This RFC says
how they are built, and what must never happen: a token lost, a payment taken twice, or an item copied.

Left out: the prices, which do not change for now, and the shops, which belong to `trade`.

## Design

### Services

| Service | What the other modules call |
|---|---|
| `Wallet` | `pay` and `give` pocket money, with a reason |
| `Tokens` | `pay`, `give`, `refund` and `balance`, with a reason, and the invoices of a player, connected or not |
| `TokenCashier` | Sells something for tokens: takes the payment, tells the player, then delivers |
| `Bank` | Opens the bank of a player |
| `Boosters` | The booster that is active now |

A reason is an enum value, such as `SHOP`, `QUEST` or `DEATH`. It is shown on the invoice, and it tells the statistics where the
money comes from and where it goes.

### Tokens

Tokens are bought with real money, so the database is the only truth. A payment is one transaction: it takes the tokens if the
balance is high enough, and writes the invoice. Either both happen or none.

```mermaid
sequenceDiagram
    participant Module as trade
    participant Tokens
    participant Database as MariaDB

    Module->>Tokens: pay(player, 200, SKIN)
    Tokens->>Database: take 200 if the balance allows it, write the invoice
    alt enough tokens
        Tokens-->>Module: paid, invoice 334
        Module->>Module: gives the skin
    else not enough, or database error
        Tokens-->>Module: refused
    end
```

The answer arrives a moment later, because the database is read off the main thread. The balance shown on the screen is a copy in
memory, which never decides a payment. See [ADR 0001](../adr/0001-tokens-are-paid-in-the-database.md).

### Bank

The money and the level of the bank are a session of `core`. The items are loaded when the bank opens and saved as soon as it
closes, without waiting for the five minutes.

The buttons are never in the same inventory as the items. An arrow or a glass pane can therefore be stored like any other item.

### Boosters

One booster is active, and the others wait in line. The end date is stored, so a restart changes nothing. When a booster starts
or ends, `BoosterStartedEvent` or `BoosterEndedEvent` is published. The experience, the money and the PhatLoots bonus then stop
at the same time.

### Tables

| Table | Content |
|---|---|
| `economy_tokens` | The balance of each player |
| `economy_invoices` | Every change of tokens: amount, balance after, reason, detail, who did it, date |
| `economy_bank_accounts` | Money and level of the bank |
| `economy_bank_items` | One row for each stored item |
| `economy_boosters` | Buyer, level, duration, state, start and end |

`jetonsdb.yml` and `jeton_history` are copied once, the first time the module starts. The files are not deleted.

### Events

`TokensChangedEvent`, `MoneyChangedEvent`, `BoosterStartedEvent` and `BoosterEndedEvent`. The last screen of each, such as the
scoreboard, listens to them.

### Commands

| Command | Who | What it does |
|---|---|---|
| `/invoices` | Players | A menu with the invoices, the newest first |
| `/invoices <player>` | Staff | The same, also for a disconnected player |
| `/tokens` | Players | Shows the balance |
| `/tokens give, take or set <player> <amount>` | Administrators | Asks for a confirmation when the balance becomes negative |
| `/bank` | Administrators | Opens their bank anywhere |
| `/bank open <player>` | The Citizens NPC | Opens the bank for the player who clicked |
| `/bank see <player>` | Staff | Shows the bank of a player |
| `/booster` | Players | Shows the active booster and the line |
| `/bank set money` and `/bank set upgrade` | Administrators | Changes the bank of a connected player |
| `/booster create` and `/booster stop` | Administrators | A free booster, or the end of the current one |

`/facture` and `/jeton` still work, as other names of the same commands.

## Edge cases

| Case | What happens |
|---|---|
| Two clicks on the same purchase | The database accepts each payment only if the balance allows it. The menu also blocks while it waits |
| The player leaves between the payment and the delivery | A skin or a booster does not need the player, so it is delivered. Otherwise the tokens are given back, with an invoice |
| The server crashes between the payment and the delivery | The invoice shows it, and the staff can refund |
| The database does not answer | The payment is refused, with a message |
| A quest gives tokens while the database does not answer | The gift is tried again every minute. It is written to the log, so it can be given by hand after a crash |
| A player dies | They lose half of their pocket money. A killer receives it, and the booster bonus is paid by the server |
| A player without money dies | No message |
| A deposit with cents, or close to the limit | The cents stay in the pocket. What fits is deposited |
| The bonus permission of the bank ends with items in the extra slots | The items stay, and can be taken out but not put in |
| The staff looks at a bank while the player uses it | Read only, so nothing can be copied |
| The server crashes with a bank closed just before | The bank and the inventory both go back to the last save of the world |
| A player kills a peaceful creature during a booster | No money, only the monsters give some |
| Same player buys a second booster | It extends the first one when the level is the same. Otherwise it waits in line |
| A waiting booster is cancelled | Refunded in full. A booster that started is not refunded |
| `/bank` or `/invoices` with an unknown name | A clear message |

## Tests

Written before the code:

- **Tokens:** on a real MariaDB, with fifty payments at the same time that can never go below zero, a failure in the middle, and
  the copy of the old data run twice.
- **Bank:** every limit of the table of levels, cents, and each kind of item that was deleted by the old menu.
- **Boosters:** the line, the extension, the cancellation and a restart, with a fake clock.
- **Death:** with and without killer, with a booster, without money.

## Decisions

1. **Level 7 of the bank** cost 100,000 $ and gave nothing, so it is removed.
2. **The staff in the bank of a player** can only look.
3. **The old invoices** are copied with the tokens, because they explain the balances.
4. **The command names** are English, with the French ones kept as other names.
5. **The workshop** writes one invoice for each craft, and each payment for this craft adds to it.
6. **`/bank set`** stays, for the tests and to help a player. Each use is written in the console.
7. **The boosters** add 1, 2 or 3 points to the chance of each PhatLoots item, instead of 5, 10 or 15. The values are in
   `config.yml`.
8. **The test tokens** of three members of the staff are not copied.
9. **The ranks** multiply the slots of the bank by 2, 3 or 4 at every level, instead of adding chests from level 5.

## After this module

Fireland now keeps the pocket money itself, and saves it with the world: [ADR 0003](../adr/0003-fireland-keeps-the-pocket-money.md).
The tokens won in the game follow the world too: [ADR 0004](../adr/0004-won-tokens-are-saved-with-the-world.md). Those spent on a
craft will do the same when the crafts move to the sessions.
