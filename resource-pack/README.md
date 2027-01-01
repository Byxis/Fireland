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
- `assets/minecraft/items/rooted_dirt.json`: a rooted dirt with the custom model data 1 is the cross of a buried stash. Its model and its
  texture are `stash_cross` in `assets/fireland`.
- `assets/minecraft/items/barrel.json`: a barrel with the custom model data 1 to 7 is a crate of the supply drop, on the ground or
  falling, or its parachute. Their models and their texture are `supply_drop*` in `assets/fireland`.
- The notebook, see [RFC 0001](../notebook/docs/rfc/0001-survivor-notebook.md):
  - `assets/minecraft/textures/gui/book.png` and `textures/gui/sprites/widget/page_*.png`: the paper and the arrows of every book of the
    game, so the notes of the map are old papers too.
  - `assets/minecraft/textures/gui/sprites/recipe_book/button*.png`: the button of the inventory that opens it.
  - `assets/fireland/font/notebook.json`: the handwriting, the strokes, the scribbles and the tick on a photo. A letter that it does not
    have comes from the game.
  - `assets/fireland/font/notebook/`: the sketches, one file each, of 114 by 66 pixels, and the photos of the nests, held by tape, of 113
    by 68 pixels. `sketch` in `notebook.yml` names the file.

- The menus drawn over the chest, see [ADR 0012](../core/docs/adr/0012-menus-drawn-by-the-resource-pack.md) and
  [ADR 0013](../core/docs/adr/0013-cards-drawn-over-several-slots.md) of core. In `assets/fireland/`:
  - `font/menu_panel.json`: the panel that the menus share, for each number of rows.
  - `font/menu/`: the menus with their own drawing. The images are in `textures/font/menu/`, one for each language.
  - `font/menu_text/`, `font/menu_digits/`, `font/menu_tiles/`, `font/menu_boards/`, `font/menu_signs/`, `font/menu_letters/`,
    `font/menu_blueprints/`, `font/menu_states/` and `font/space.json`: write a number, a colored square, a board, a sign, a name, or the
    blueprint and the state of a build zone at a place of the menu. The name of a file is its height.
  - `font/storage_panel.json`: the metal case of the chests that hold items, one character for each number of rows.
  - `items/menu/`, `models/item/menu/` and `textures/item/menu/`: the buttons and the states.
  - `textures/font/token.png`: the symbol `⛁` of the tokens, to replace by the one of the pack of the server.

A player without the resource pack sees the French names of the items, the vanilla names and icons of the effects, nothing around the
screen, and a flat patch of rooted dirt on each buried stash.
Their notebook has the letters of the game and no sketch.
They also see the menus as plain chests.
