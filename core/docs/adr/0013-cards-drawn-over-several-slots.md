# ADR 0013: a menu can have cards drawn over several slots

- Status: proposed
- Date: 2026-12-24

## Context

The common panel of [ADR 0012](0012-menus-drawn-by-the-resource-pack.md) keeps one item for each button. The menus of the factions, the
bunkers, the quests, the boosters and the bank should look like the main menu, with large cards. The plain chest must stay the same for
a player without the pack.

## Decision

- `Menu` keeps two sets of buttons. `set(slot, card, button)` puts the button in one slot of the plain chest, and in every slot of its
  `MenuCard` in the drawn menu. The player sees one of the two sets, chosen when the menu opens.
- `MenuDrawing` names the drawing of a menu: the font `fireland:menu/<name>`, with one character for each language.
- `MenuText` writes a number on a drawing. The fonts `menu_text/<y>` and `menu_digits/<y>` put it `<y>` pixels under the top of the chest. `MenuTile`, `MenuBoard` and `MenuSign` draw a colored
  square, a board of three slots or a sign in the same way, to show the state of a place in a list.
- What changes, such as a padlock or a check mark, is a `MenuModel` in one slot of the card. It is never in the drawing.

## Other options

- One drawing for each state of a menu: six perks already make dozens of images.
- Write the names of the cards with the fonts: the letters of the game are too wide for a card.

## Consequences

- A new name on a card needs new images, one for each language.
- A new height for a number needs a new font file. The tests of each menu check, with `ResourcePack.missingFor`, that the pack has every font,
  character and model that the menu uses.
- The number of quests, of chests and of boosters is fixed in the drawings.
