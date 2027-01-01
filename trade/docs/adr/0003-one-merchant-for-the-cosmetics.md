# ADR 0003: one merchant for the cosmetics

- Status: accepted
- Date: 2027-01-01

## Context

The skins of the weapons and the familiars each had their merchant, and the looks of the bunkers could not be bought.

## Decision

- The shops `skin`, `bunker_skin` and `pets` share one menu, with a tab each. `/shop <shop> <player>` opens it on the tab of the shop,
  so there is no new command and one NPC is enough.
- Each look of the bunkers costs 500 tokens and is always on sale. Only the skins of the weapons rotate.
- The familiars keep their list and their prices.
- The menu of a bunker shows the look in use and the looks that the leader owns.
- The furniture of the bunkers comes later.

## Consequences

- A fourth tab needs a line in `CosmeticTab`, narrower tabs and new drawings.
- A look added to `bunkers.yml` must also be added to `shops.yml` to be sold.
