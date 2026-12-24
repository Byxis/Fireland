# ADR 0001: the factions are saved with the world

- Status: accepted with [RFC 0001](../rfc/0001-faction-module.md), completed by
  [ADR 0010 of core](../../../core/docs/adr/0010-one-save-for-everyone.md), which saves everyone when a member leaves and removes the
  last limit of the consequences
- Date: 2026-12-23

## Context

A member moves money from their pocket to the treasury, and items from their inventory to a chest of the bunker. The pocket and the
inventory are [saved with the world](../../../core/docs/adr/0008-save-the-players-with-the-world.md). If the faction is saved at
another moment, a crash gives the money or the items twice, or loses them.

The upgrade of a bunker is harder. It takes money from the treasury and tokens from the leader, and tokens spent on a bunker are
written at once today. Example: a member deposits 15,000 $, the leader upgrades, and the server crashes one minute later. The
upgrade is kept, and the member gets the 15,000 $ back.

## Decision

Everything a faction owns is in memory and saved with the world, through `SavedWithWorld`: members, treasury, level, perks, bunker,
chests, zones and bounties. When a member leaves the server, everything is saved at the same moment as their inventory.

The upgrade of a bunker also waits for the world, with its tokens. The invoice is `PENDING` until the save, and a crash cancels it
and gives the tokens back. The economy module already has these states for the
[tokens won in the game](../../../economy/docs/adr/0004-won-tokens-are-saved-with-the-world.md), and plans the same for the crafts.

## Other options

- **Write the upgrade at once, as the current rule says:** the example above gives free money after a crash.
- **Write every change of a faction at once:** the pocket and the inventory would still be older than the faction.
- **Pay the upgrade with tokens only:** no mixed payment any more, but this changes the price that was decided.

## Consequences

- After a crash, the members and their faction go back to the same moment, at most five minutes before.
- `economy` accepts a payment that waits for the world, see
  [its ADR 0005](../../../economy/docs/adr/0005-a-payment-can-wait-for-the-world.md).
- The money of the treasury and the new level of the bunker change in the same tick, after the tokens. No save can fall between them.
- One limit stays, the same as with a chest of the world: if a member leaves, their faction is saved with the recent deposits of the
  others, who are not saved yet. A crash in the next minutes gives these deposits twice.
