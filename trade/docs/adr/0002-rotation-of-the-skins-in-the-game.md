# ADR 0002: the rotation of the skins is prepared in the game

- Status: accepted
- Date: 2026-12-24

## Context

The shop of the skins shows only some of them, thanks to the column `do_show` of the table `item_shop`. Until now, changing them
needed an SQL statement. The staff wants to do it in the game, without anybody present at the date of the change.

## Decision

The staff chooses the skins on sale by hand, and can prepare the next rotation with its date. The server starts it alone.

The rotation stays in the database, even if the shops move to files, see [ADR 0001](0001-shops-and-recipes-in-files.md): the prices
belong to Git, but what is on sale this week belongs to the staff. Until the shops move, `do_show` remains the only place
that says whether a skin is on sale. The next rotation is in `trade_next_skins` and `trade_skin_rotation`.

Every change is one transaction, written at once. It does not wait for the save of the world, because it gives nothing to a player.

## Other options

- **By hand only:** nothing changes when the staff is absent.
- **A random draw each week:** the staff would not choose what is sold together.

## Consequences

- A crash keeps the old skins on sale or the new ones, never a mix, and the prepared rotation is not lost.
- The shop checks at each purchase that the article is still on sale.
- When the shops move to files, `do_show` must be copied to a table of this module.
