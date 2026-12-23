# ADR 0005: a payment can wait for the save of the world

- Status: accepted, completes [ADR 0004](0004-won-tokens-are-saved-with-the-world.md)
- Date: 2026-12-23

## Context

The upgrade of a bunker costs money and tokens. The money and the bunker are saved with the world. If the tokens were taken for
good at once, a crash before the save would give back the money, undo the upgrade and keep the tokens. A crash must undo
everything together or nothing, so that nobody has to be refunded.

## Decision

`Purchase.savedWithWorld()` marks such a payment. The database still decides at once, so the balance never goes below zero, but the
invoice is `PENDING` like the one of a gift. The next save of the world confirms it. After a crash, the start cancels it and gives
the tokens back.

An invoice that was refunded before the crash is not given back a second time. An invoice shared by several payments cannot
wait, because its payments could be on both sides of a save.

## Other options

- **Take the tokens in the save itself:** the player could spend them elsewhere before the save.
- **Save the world after each upgrade:** the server would freeze at each upgrade.

## Consequences

- What is bought must be saved with the world too, and never on its own.
- A purchase that is written at once, such as a skin, stays a normal payment.
