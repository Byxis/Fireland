# Resource pack

The texts and the icons that the resource pack of the server needs. Copy the `assets` folder into the resource pack, then upload it.

- `assets/fireland/lang/fr_fr.json`: the texts in French. The tests check that they are the ones of `items.yml`.
- `assets/fireland/lang/en_us.json`: the texts in English, also shown in every other language.

- `assets/minecraft/lang/`: the names of the effects that the server uses for its own states, see
  [ADR 0002](../survival/docs/adr/0002-states-shown-as-vanilla-effects.md).
- `assets/minecraft/textures/mob_effect/`: their icons.
- `assets/fireland/textures/misc/gas_mask_0.png` to `gas_mask_4.png`: what a player sees through a gas mask, from new to worn out, see
  [ADR 0003](../survival/docs/adr/0003-gas-mask-drawn-by-the-game.md). The game stretches them over the whole screen.

A player without the resource pack sees the French names of the items, the vanilla names and icons of the effects, and nothing around
the screen with a gas mask.
