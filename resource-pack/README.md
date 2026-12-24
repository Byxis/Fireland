# Resource pack

The texts and the icons that the resource pack of the server needs. Copy the `assets` folder into the resource pack, then upload it.

- `assets/fireland/lang/fr_fr.json`: the texts in French. The tests check that they are the ones of `items.yml`.
- `assets/fireland/lang/en_us.json`: the texts in English, also shown in every other language.

- `assets/minecraft/lang/`: the names of the effects that the server uses for its own states, see
  [ADR 0002](../survival/docs/adr/0002-states-shown-as-vanilla-effects.md).
- `assets/minecraft/textures/mob_effect/`: their icons.
- `assets/fireland/textures/misc/gas_mask_0.png` to `gas_mask_4.png`: what a player sees through a gas mask, from new to worn out, see
  [ADR 0003](../survival/docs/adr/0003-gas-mask-drawn-by-the-game.md). The game stretches them over the whole screen.
- `assets/fireland/textures/misc/spores_*.png`, `blood_*.png` and `flash_*.png`: the smoke, the blood and the white veil on the screen,
  see [ADR 0005](../survival/docs/adr/0005-screen-effects-in-unused-slots.md).
- `assets/fireland/sounds.json` and `assets/fireland/sounds/ear_ringing.ogg`: the ears that ring after an explosion.

- The menus drawn over the chest, see [ADR 0011](../core/docs/adr/0011-menus-drawn-by-the-resource-pack.md) and
  [ADR 0012](../core/docs/adr/0012-cards-drawn-over-several-slots.md) of core. In `assets/fireland/`:
  - `font/menu_panel.json`: the panel that the menus share, for each number of rows.
  - `font/menu/`: the menus with their own drawing. The images are in `textures/font/menu/`, one for each language.
  - `font/menu_text/`, `font/menu_digits/`, `font/menu_tiles/`, `font/menu_boards/`, `font/menu_signs/` and `font/space.json`: write a number, a colored square, a board or a sign at a place of the menu. The name of a file is its height.
  - `font/storage_panel.json`: the metal case of the chests that hold items, one character for each number of rows.
  - `items/menu/`, `models/item/menu/` and `textures/item/menu/`: the buttons and the states.
  - `textures/font/token.png`: the symbol `⛁` of the tokens, to replace by the one of the pack of the server.

A player without the resource pack sees the French names of the items, the vanilla names and icons of the effects, and nothing around
the screen.
They also see the menus as plain chests.
