# ADR 0005: screen effects in unused slots

- Status: accepted with this change
- Date: 2026-12-24

## Context

The smoke of the spores, the blood of a wound and the veil of an explosion must cover the view of one player for a few seconds. They
must hide neither the titles nor the real helmet, and work together with the edge of the gas mask of
[ADR 0003](0003-gas-mask-drawn-by-the-game.md).

## Decision

The game draws the image of an item for every equipment slot, not only for the head. The body of a player also has the slots of the
animals, `BODY` and `SADDLE`, which no inventory shows and the game never uses for a player. The server tells the game of that player,
and nobody else, that they wear an item with an image there. An effect fades because the plugin sends the next image.

The blood and the smoke share `BODY`, where the blood comes first. The veil uses `SADDLE`, which is drawn over it.

The damage that a player really takes starts the blood and the veil. The plugin therefore needs no rule for the safe zones, the
factions, the walls or the kind of weapon.

## Other options

- **A character of a font in a title:** it hides the other titles, and its size depends on the settings of each player.
- **A false helmet:** the real one, or the gas mask, would disappear from the screen and from the inventory.
- **The distance to the explosion:** a wall, a safe zone or a molotov would each need their own rule.

## Consequences

- The item only exists on the screen: it cannot be taken, dropped, saved or duplicated.
- An update of the game could stop drawing these slots. The bots of `server-tests` check that the images are sent, not that they are
  drawn, so look at the screen after an update.
- One image at a time in each slot, so the smoke disappears while there is blood.
- An explosion that hurts nobody, such as a flashbang, makes no veil.
