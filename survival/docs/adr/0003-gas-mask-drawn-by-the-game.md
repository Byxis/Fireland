# ADR 0003: gas mask drawn by the game

- Status: accepted with this change
- Date: 2026-12-24

## Context

A player who wears a gas mask should see its edge around the screen, and cracks as it wears out, without a mod. The view must stay
clear enough to fight.

## Decision

The game can already draw an image over the view of a player who wears an item, as it does for a carved pumpkin. The image is named in
the `equippable` component of the item. The plugin writes this component in the worn gas mask, and changes the image at 75, 50, 25 and
0 % of its durability. It does so when the mask is put on with a click, when it wears out, and every two seconds for any other way.

The image is under the hearts, the hotbar and the texts, and only shows in first person.

The plugin only does it for a player who loaded the resource pack. Without the image, the game would fill the screen with its purple
and black squares.

## Other options

- **A character of a font in a title:** it can be animated, but it hides the other titles and its size depends on the settings of
  each player.
- **A shader:** any effect is possible, but it breaks with each version of the game and with some mods.
- **A carved pumpkin sent as a false helmet:** one image only, and the other players or the inventory would show a pumpkin.

## Consequences

- The image is stretched to the shape of the screen. It is drawn for a 16:9 screen.
- The resource pack must be on the server before the plugin, otherwise the screen of the wearers is hidden.
- A gas mask that was worn does not stack with a new one, even if it lost nothing.
- A gas mask that was worn can also be put on by hand in the helmet slot.
