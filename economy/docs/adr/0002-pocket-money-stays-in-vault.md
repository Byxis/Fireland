# ADR 0002: pocket money stays in Vault

- Status: proposed, accepted with [RFC 0001](../rfc/0001-economy-module.md)
- Date: 2026-12-13

## Context

EssentialsX keeps the pocket money, and Fireland reads it through Vault. Other plugins can use it too. We could store it
ourselves, like the tokens.

## Decision

Pocket money stays in EssentialsX. The other modules use our `Wallet`, and only `Wallet` knows Vault.

## Other options

- **Store it in our database:** one transaction could cover a whole purchase, but Fireland would have to provide the economy to
  the other plugins, and copy what EssentialsX already does.

## Consequences

- A test replaces `Wallet` without any server.
- Going from the pocket to the bank touches two plugins. A crash at that exact moment can lose or copy the amount.
- Changing our mind later only changes `Wallet`.
