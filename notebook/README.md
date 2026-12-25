# notebook

The notebook that each player fills while they play: the rules of the game they meet, the infected they kill, the places they discover and
the notes they read. This module uses `core`, `common`, `world` for the notes and `nest` for the expeditions.

- Design: [RFC 0001, the survivor's notebook](docs/rfc/0001-survivor-notebook.md)
- Decision: [ADR 0001, the page of a nest tells what is true now](docs/adr/0001-nest-pages-tell-what-is-true-now.md)
- Diagrams: [architecture](docs/architecture.md)

## Open it

The button of the recipes in the inventory opens the notebook, in place of the recipes. It is a book on the screen, never an item.

| Command | Who | What it does |
|---|---|---|
| `/notebook`, `/carnet` | Everyone | Opens the notebook, also in creative mode, which has no such button |
| `/notebook read <note>` | Everyone | Opens again a paper already read. The links of the notebook use it |

## The pages

| Kind | Appears | Complete |
|---|---|---|
| Guide | At the first of its facts, such as the first infection | At once |
| Creature | At the first threshold of kills | At the last threshold |
| Nest | At the start of the first expedition there | At the first victory |
| Place | At the entrance in its region | When every note is read and its nest is won |

- An unknown page, and a sentence still missing, is shown as `? ? ?`.
- Something new shows a line above the hotbar. A complete page shows a title, once.
- The page of a nest says whether the boss was beaten, when the tokens can be won again and whether the player can enter now. The summary
  crosses out a nest that the player cannot enter again yet, and shows the days left before its tokens.
- A complete page gives its letter, if one is written.
- Nothing is kept in creative and spectator mode.

What a player did is a session of `core`, saved with the world. Whether a page is complete is never stored: it is calculated from what the
player did, so a change in the files applies to everybody.

## Add a page

1. Add it to `guide`, `creatures`, `nests` or `places` in `notebook.yml`. Its name is only used by the files.
2. Write its title and its text under the same name in `notebook_fr.yml` and `notebook_en.yml`. A creature has one sentence for each
   threshold. A nest has only a title, of 16 letters at most: its sentences are in the messages of the plugin. A test
   checks that every shipped page fits in the book.
3. Optional: draw a sketch, see the [resource pack](../resource-pack/README.md), and give its name in `sketch`. The page then has room for
   four lines of text.
4. For the notes of a place, write their name with `/fnote`. At the start, the log lists the names that no note has.

A page has 14 lines of 114 pixels. `BookStyle` has two looks: `DrawnStyle` with the resource pack, `PlainStyle` without it.

A mistake in these files stops the start, and the log names the wrong value.
