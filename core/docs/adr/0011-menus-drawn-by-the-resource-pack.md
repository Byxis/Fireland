# ADR 0011: the menus are drawn by the resource pack

- Status: proposed
- Date: 2026-12-24

## Context

Every menu should have the look of the main one, without changing each of them, and still work for a player who refuses the pack.

## Decision

`MenuListener` draws a menu when it opens, for a player who loaded the resource pack. The title gets a panel for its number of rows,
and the common buttons get their model from `MenuModel`. A module creates its menu as before, and knows nothing about the pack.
A menu with its own drawing, like the main one, is created without the panel.

The chests of the bank and of the bunkers, and the backpacks, hold real items and are not a `Menu`. They implement `MenuStorage`, and the
listener draws a metal case for them in the same way. It never blocks their items.

## Other options

- Ask each menu to draw itself: the same code in every module, and one forgotten menu keeps the grey chest.
- Replace the texture of the chest in the resource pack: the real chests of the game would change too.

## Consequences

- A new menu has the look at once. A look change is only a new image.
- A menu needs `MenuLayout`, because the last row of the panel has no slot frames.
- MockBukkit does not know the item models, so the bots check the drawn buttons.
