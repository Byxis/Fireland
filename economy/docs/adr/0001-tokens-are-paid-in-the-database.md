# ADR 0001: tokens are paid in the database

- Status: proposed, accepted with [RFC 0001](../rfc/0001-economy-module.md)
- Date: 2026-12-13

## Context

Tokens are bought with real money. Today the balance is in a YAML file and the invoices are in the database, so a crash can keep
one and lose the other.

## Decision

The balance and the invoices are in the database, and each payment changes both in one transaction. The database checks the
balance itself.

## Other options

- **Pay in memory and save later:** the answer is immediate, but a crash can give the tokens back while the player keeps the item.
- **Calculate the balance from the invoices:** no balance to keep equal, but slower, and one wrong old invoice changes the balance.

## Consequences

- A module that takes tokens must wait for the answer before it gives anything.
- Tokens cannot be spent while the database is down.
- Every token can be explained by an invoice, including the ones given by the staff.
