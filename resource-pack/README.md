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

- `assets/fireland/font/`, `assets/fireland/textures/font/` and `assets/fireland/items/empty.json`: the main menu drawn over the chest,
  see [ADR 0001 of hub](../hub/docs/adr/0001-menu-drawn-in-the-title.md). The panel and the buttons of every other menu are there too, see
  [ADR 0011 of core](../core/docs/adr/0011-menus-drawn-by-the-resource-pack.md). `menu_fr.png` and `menu_en.png` hold the names of the cards.
  `token.png` is the symbol `⛁` of the tokens, to replace by the one of the pack of the server.

A player without the resource pack sees the French names of the items, the vanilla names and icons of the effects, and nothing around
the screen.
They also see the main menu as a plain chest.
