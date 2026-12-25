# ADR 0014: a player sorts their inventory under an open menu

- Status: accepted, changes one case of [RFC 0002](../rfc/0002-sessions-menus-permissions-events.md)
- Date: 2026-12-25

## Context

A menu blocked every click, even in the inventory of the player. It was safe, but a player had to close the menu to move an item. They
must be able to sort their inventory at any time, without taking an icon of the menu and without losing an item in it.

## Decision

`MenuListener` still blocks everything on the menu, and lets the clicks that only touch the inventory of the player:

| Action in the inventory of the player | Result |
|---|---|
| Left or right click, number key, left hand key, drop | As in a chest |
| Item spread over several slots | Done if every slot is in the inventory, refused if one is in the menu |
| Shift and click | The item goes from the bag to the hotbar, or from the hotbar to the bag, never into the menu |
| Double click to gather | Refused if an icon of the menu has the same material, because the game would gather it too |
| Any other click, even one that a later version adds | Refused |

A button clicked with an item on the cursor first puts this item back in the inventory. Otherwise the game could throw it on the
ground, when the button gives an item that fills the last place and then opens another menu.

## Other options

- **Block Shift too:** simpler, but players use it all the time to sort.
- **Gather by hand on a double click:** it would work with every icon, for more code and a rare case.

## Consequences

- Every menu made with `Menu` has it, with no change in its module.
- A menu cannot trust the inventory that it saw when it opened. Each action reads it again.
- An item can be on the cursor during a save, as with a chest. ADR 0011 keeps it after a crash.
