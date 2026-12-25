# ADR 0001: the main menu is drawn in the title of the chest

- Status: proposed
- Date: 2026-12-24

## Context

The main menu should have its own look instead of a grey chest. The players have no mod, only the resource pack of the server.

## Decision

The title of the chest holds one character of the font `fireland:menu/main`. Its image is the whole menu, with one image for each language.
The items in the slots are invisible, with the model `fireland:menu/empty`, and every slot under a card opens it. The money, the tokens and
the level are written after the image, with fonts that place them lower. A player who did not load the pack keeps the plain chest.

## Other options

- Replace the texture of the chest in the resource pack: every chest of the game would change.
- Core shaders: they break at each version of the game, and some mods replace them.
- The Dialogs of the game: their buttons cannot have an image of their own shape and place.

## Consequences

- The clicks and the protection of the items stay the ones of `Menu`, without packets.
- The game writes "Inventory" over the image, in `#404040`. The image has a band of this exact color there, which hides it.
- The game lights one slot under the mouse, not the whole card. This light is shared by every menu.
- The name of a card is in the image: a new name needs a new image. The name shown under the mouse comes from the messages.
- The drawing uses the shared classes of the core, see [ADR 0013 of core](../../../core/docs/adr/0013-cards-drawn-over-several-slots.md).
