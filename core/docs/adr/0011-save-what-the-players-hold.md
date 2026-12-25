# ADR 0011: save what the players hold

- Status: accepted, completes [ADR 0010](0010-one-save-for-everyone.md)
- Date: 2026-12-24

## Context

Paper saves the inventory of a player, but not the item on their cursor, nor the ones in the slots of a workstation, such as the
crafting grid. The bots of `server-tests` showed two problems on a real server.

- **A crash lost these items.** The chest they came from was already saved without them. Each departure of a player saves
  everybody, so it could happen at any time.
- **A player who disconnected found them on the ground.** Anybody could take them, or they disappeared after five minutes.

## Decision

`HeldItems` writes these items in the persistent data of the player, which Paper saves in the same file as the inventory.

- During a save, they are written just before the players and removed just after. No item moves, so the player sees nothing.
- When a player disconnects, they move to these data instead of falling. If the player dies by leaving, they fall with the inventory.
- When the player joins, they go in the inventory, after the listeners that teleport. What does not fit falls at their feet, and
  only this player can pick it up.

The result of a workstation is not saved, because it does not exist until the player takes it.

## Other options

- **Put the items in the inventory at each save:** the player would see the item leave their cursor during a click, and it needs
  another place when the inventory is full.
- **Write them in the database:** the inventory and the database are two systems, so a crash between them could lose or copy an item.

## Consequences

- After a crash, a held item is in the inventory, even if the player put it in a chest after the save. The chest goes back too.
- A plugin that shows a menu in a real anvil must empty it when it closes, at a priority below `HIGHEST`, or its icon is given to
  a player who disconnects.
- The items in the crafting grid of a modified game that hides them while a chest is open are not seen.
