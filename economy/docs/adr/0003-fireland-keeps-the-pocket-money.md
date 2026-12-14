# ADR 0003: Fireland keeps the pocket money

- Status: accepted, replaces [ADR 0002](0002-pocket-money-stays-in-vault.md)
- Date: 2026-12-14

## Context

EssentialsX saved the pocket money at once, while the inventories and the bank were saved later. A crash could keep a bought item
and give the money back, or copy the money of a deposit.

## Decision

Fireland keeps the pocket money in `economy_pocket_money`. All the balances stay in memory and are saved with the world, by the
rule of `core`. `VaultEconomy` gives them to the other plugins, so nothing changes for them. `/balance`, `/pay` and `/eco`
replace the commands of EssentialsX.

## Other options

- **A session for each connected player:** the other plugins can pay a player who is away, so the database would have to answer on
  the main thread.

## Consequences

- A purchase, a sale and a deposit in the bank are saved together with the inventory.
- The memory holds one number for each player who ever came, which is nothing for a few thousand players.
- A change made by hand in the table while the server runs is lost. Use `/eco`.
- The signs and the `/sell` command of EssentialsX would still use its own money. The server uses neither.
