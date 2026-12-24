# economy

Pocket money, tokens, invoices, bank and boosters. This module only uses `core` and `common`.

- Design: [RFC 0001, the economy module](docs/rfc/0001-economy-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions:
  - [ADR 0001, tokens are paid in the database](docs/adr/0001-tokens-are-paid-in-the-database.md)
  - [ADR 0002, pocket money stays in Vault](docs/adr/0002-pocket-money-stays-in-vault.md), replaced by the next one
  - [ADR 0003, Fireland keeps the pocket money](docs/adr/0003-fireland-keeps-the-pocket-money.md)
  - [ADR 0004, the tokens won in the game are saved with the world](docs/adr/0004-won-tokens-are-saved-with-the-world.md)
  - [ADR 0005, a payment can wait for the save of the world](docs/adr/0005-a-payment-can-wait-for-the-world.md)

## Use it

Every change has a `Reason`. The invoices and the statistics show it, so add a value when none fits. The names are stored:
never change them.

### Pocket money

```java
if (economy.wallet().pay(player, new BigDecimal("1500"), Reason.SHOP))
{
    giveItem(player);
}
```

The money is saved with the world, like the items of the bank. The other plugins use it through Vault.

### Tokens

The answer comes a moment later, because the database decides. Deliver in the answer, never before. A second click while the
player waits is ignored.

```java
economy.cashier().charge(player, Purchase.of(200, Reason.TRAVEL, "Harbour"), invoice -> openTheDoor(player));
economy.tokens().give(playerId, 5, Reason.QUEST, "");
```

`tokens().give(...)` is for what is won in the game: it is shown at once and saved with the world. If it is spent before
the save, its invoice is pending, and a crash cancels it.

When what is bought is saved with the world, like the upgrade of a bunker, the payment waits for the same save with
`Purchase.of(...).savedWithWorld()`. A crash before it undoes both.

What cannot be delivered is given back with `tokens().refund(...)`. `tokens().balance(...)` is only there to be shown, and it is
empty while the database does not answer.

Payments that belong together go on one invoice with `groupedAs(...)`. The workshop does it: one craft, one invoice.

A permission, such as a skin, is sold with `unlocks()`. A crash after the payment only delays it until the next start:

```java
economy.unlocks().sell(player, Purchase.of(200, Reason.SKIN, "M4 winter"), "csp.skin.Winter", () -> thank(player));
```

### Events

`MoneyChangedEvent`, `TokensChangedEvent`, `BoosterStartedEvent` and `BoosterEndedEvent`.

## Commands

| Command | Other names | Permission |
|---|---|---|
| `/balance` | `/bal`, `/money`, `/solde` | `fireland.money.view`, given to everyone |
| `/balance <player>` | | `fireland.money.others` |
| `/baltop [page]` | `/balancetop`, `/moneytop` | `fireland.money.top`, given to everyone. It counts the pocket and the bank |
| `/baltop hide or show <player>` and `/baltop hidden` | | `fireland.money.hide` |
| `/pay <player> <amount>` | `/payer` | `fireland.money.pay`, given to everyone |
| `/eco give, take or set <player> <amount>` | `/economy` | `fireland.money.manage` |
| `/tokens` | `/jeton`, `/jetons`, `/jt` | `fireland.tokens.view`, given to everyone |
| `/tokens give, take or set <player> <amount>` | | `fireland.tokens.manage` |
| `/invoices` | `/facture`, `/factures` | `fireland.invoices.view`, given to everyone |
| `/invoices <player>` | | `fireland.invoices.others` |
| `/bank` and `/bank open <player>` | | `fireland.bank.open` |
| `/bank see <player>` | | `fireland.bank.see` |
| `/bank set money or upgrade <player> <value>` | | `fireland.bank.set`, each use is written in the console |
| `/booster` | | `fireland.booster.view`, given to everyone |
| `/booster create <level> <hours>` and `/booster stop` | | `fireland.booster.manage` |

`fireland.bank.bonus.1`, `.2` and `.3` are the ranks Mercenary, Strategist and Veteran. They multiply the slots of the bank by 2, 3
and 4 at every level, up to 216 for a Veteran. Only the best rank of a player counts.

## Configuration

| Key of `config.yml` | What it does |
|---|---|
| `economy.tokens.reset-at-copy` | The players whose old tokens came from tests. They start with zero |
| `economy.booster.loot-bonus` | What a booster of level 1, 2 and 3 adds to the chance of each PhatLoots item, in points |

## Tests

The tests of the tokens, the bank and the boosters need Docker, because they use a real MariaDB. The other modules can use
`MemoryWallet` from the test fixtures instead.
