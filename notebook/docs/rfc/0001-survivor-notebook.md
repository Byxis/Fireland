# RFC 0001: the survivor's notebook

- Status: draft
- Date: 2026-12-24

## Goal

Each player has a notebook that fills itself while they play: the infected they kill, the places they discover, the notes they read.
A complete page gives a piece of the story of the island, written by Fyrelix. It is also the guide of the game, to read without
leaving it.

It gives a reason to explore the new map and to read the notes, and it tells the story without a cutscene or a wall of text.

![The summary, a creature and a place](images/notebook-pages.png)

*Captured in the game, version 1.21.10, with a trial resource pack. The drawings are original. The sentences are examples.*

Left out:

- the achievements and the titles, planned for 6.5.0, see [Border with the achievements](#border-with-the-achievements);
- drawings or texts made by the players;
- the texts of the story, which Fyrelix writes. This document only gives them a place.

## In the game

### Opening the notebook

With the button of the recipes in the inventory, which is of no use here because the crafts of Minecraft are refused. The resource pack
draws a notebook on it. `/notebook`, or `/carnet`, does the same, for the creative mode, which has no such button.

![The button in the inventory, and the notebook it opens](images/notebook-button.png)

It opens like a book of Minecraft, with its sound and its pages to turn. The game goes on behind it, so a player who reads outside
takes a risk.

The notebook is not an item. It takes no slot, and it cannot be lost, sold, stolen or copied. A death changes nothing in it.

### Pages

| Page | Appears | Fills with | Complete when |
|---|---|---|---|
| Summary | Always | One line for each page, with a tick when it is complete. A click goes to the page | Never |
| Guide | With its first sentence | A rule of the game, one sentence for each thing lived: thirst, infection, broken legs, stealth, passes, bunkers, nests | Every sentence is written |
| Creature | At the first kill | A sketch, the number of kills, then a remark at each threshold | The last threshold is reached |
| Nest | At the start of the first expedition | A photo, the boss, the tokens and the entrance, as they are now | The nest is won |
| Place | When the player enters its region | A sketch, a remark, the papers found there, the nest if there is one | Every paper is read, and the nest is won |
| Letter | When its page is complete | The text of Fyrelix | Never |
| Papers found | At the first named note | Every named note already read, to read it again | Never |

A rule is learned by living it, sentence by sentence, see [ADR 0002](../adr/0002-each-sentence-of-a-guide-is-lived.md). The list of
sentences is in the [README](../../README.md#the-sentences-of-the-guide).

- An unknown page is a line `? ? ?` in the summary. It says that something is missing, never what.
- A remark still missing is an unreadable scribble. The player sees that there is more to learn, but not the number of kills needed.
- A discovery shows one line above the hotbar, with the sound of a pencil: "New page: the power plant". Nothing opens by itself.
- A complete page shows a title, once, and its letter appears.

### First pages

| Kind | Pages |
|---|---|
| Creatures | The eight of `experience.yml`: infected, screamer, infected dog, exploder, armored, vulture, Malabar, Chimera. Then the three other ones that infect: Putrifier, Mycoris and Rejeton, and the boss of each nest |
| Places | About eight, once the new map is final |

A rare creature asks for less: 100 kills for an infected, 3 for a Chimera. Each value is in the file.

### Reward

None for now, decided by Alexis on 2026-12-24. The letter is the reward. Money, tokens or a title can come later.

### Look

- The style stays the one of Minecraft: pixels of the size of the game, no blurred or realistic picture.
- The mood is a notebook of the field: pencil sketches, red pencil for what matters, tape, stains, letters slipped between two pages.
- The handwriting is an original pixel font, with the French accents.
- The new paper also replaces the one of every book of the game, so the notes found on the map look like old papers too.

### Border with the achievements

The achievements reward what a player does, such as 1000 kills without dying. The notebook rewards what a player learns. When both
exist, a kill counts in both, but the notebook gives no title. A complete notebook is a good achievement, with its title.

## Design

### Module

A new module `notebook`. It listens to facts and never asks the other modules for anything.

| Fact | Comes from |
|---|---|
| A creature is killed | `MythicMobDeathEvent`, as in `analytics` and `progression` |
| A player enters a region | `RegionEnteredEvent` of WGRegionEvents, as in `progression` |
| A note is read | `NoteReadEvent`, new, published by `world` |
| An expedition starts, or is won | `ExpeditionStartedEvent` and `ExpeditionWonEvent` of `nest` |
| A state of the body, a click on a block, a new world | The events of Paper |
| What the player does, such as a silenced shot or a drink | `PlayerDeedEvent` of `common` |

So `notebook` uses `core`, `common`, `world` and `nest`, and only the class that starts the modules uses `notebook`.
The rules of the pages do not depend on Bukkit.

| Class | Role |
|---|---|
| `NotebookFile` | Reads the pages and their conditions. A mistake stops the start and names the wrong value |
| `Fact`, `Progress` | What happened, and all that happened to a player. Immutable |
| `Page`, `Pages` | From the file and a `Progress`: what is known, what is complete, what is new. No Bukkit |
| `Notebooks` | Keeps a fact, and has a discovery or a complete page announced |
| `NotebookBook` | Turns the visible pages into a book |
| `RecipeButtonListener` | Opens the notebook in place of the recipes |

### The button of the recipes

A click on the button tells the server that the recipes are open, and Paper announces it with `PlayerRecipeBookSettingsChangeEvent`.
At the next tick, the listener:

1. tells the client that the recipes are closed, so the button works again and the inventory stays in its place;
2. closes the inventory, which puts back the item held by the cursor;
3. opens the notebook.

Step 1 has no method in the API of Paper, so it sends one packet of the game with ProtocolLib. The server still remembers an open panel, so
the same packet is sent when a player joins. Tried with the real client on Paper 1.21.10-130:

| Checked | Result |
|---|---|
| Click on the button | The notebook opens. The panel of the recipes shows for an instant, the time of the answer of the server |
| Inventory opened again | In its place, without the panel, and the button still works |
| Click with 10 breads on the cursor | The 10 breads are back in the inventory |

### Names of the notes

Today a note is only known by its position. It receives an optional name, such as `plant-1`, written in the window of `/fnote`.
A note without a name works as today and never enters the notebook. A named note that is moved keeps its name, so it stays read.
Two notes can have the same name: they are two copies of one paper.

The notebook keeps the name, and `world` gives the text. A corrected text is therefore corrected in every notebook.

### Files

`notebook.yml` has the conditions, `notebook_fr.yml` and `notebook_en.yml` have the texts, like the quests.

```yaml
guide:
  infection: { effects: [infested] }
creatures:
  infected: { creature: Infecte, thresholds: [1, 25, 100], sketch: infected }
places:
  power-plant: { region: centrale, notes: [plant-1, plant-2, plant-3], nest: centrale-nucleaire, sketch: power-plant }
```

The name of a page is stored for the players, so it never changes.

### Tables

| Table | Content |
|---|---|
| `notebook_kills` | Player, creature, number |
| `notebook_discoveries` | Player, kind of fact (region, note, nest, effect, block, world, deed), name |
| `notebook_news` | Player, page with something new since the last opening |

They are a session of `core`, saved with the world, so a crash brings the notebook back to the same moment as the rest. Whether a page is
complete is never stored: it comes from these facts.

### Drawing a page

The page is the real book of the game, opened with `Player.openBook`. Each sketch is a character of a font in the resource pack, as for
the drawn menus. This was tried in the real game:

| Checked | Result |
|---|---|
| Sketch, handwriting and text on a drawing | Shown in the right order |
| Click on a line of the summary, or on a letter | Goes to the right page |
| Width of a page | 114 pixels. A longer line is cut and moves the rest down, so a test measures each line |
| Height of a page | 14 lines. The sketch takes 8 |

| | Book of the game | Drawn menu, with an inventory |
|---|---|---|
| Space | One page at a time | Two pages, but only the upper half of the screen |
| Text | Free, with links | Must be drawn in the title of the menu |
| Feeling | A real book, with its pages and its sound | A chest |

The book of the game is chosen. Its limits are the text "Page 2 of 12" and the button "Done", which keep the font of the game.

A player without the resource pack would see squares instead of the drawings. The notebook then uses the font of the game, without
sketches.

```mermaid
flowchart TD
    fact["A kill, a region, a note or a nest"] --> known{"Does it change a page?"}
    known -- no --> stop["Nothing"]
    known -- yes --> record["Kept in the session of the player"]
    record --> complete{"Page complete with this fact?"}
    complete -- no --> hint["A line above the hotbar if something new is visible"]
    complete -- yes --> letter["Title, and the letter appears"]
```

## Edge cases

| Case | What happens |
|---|---|
| A page becomes harder in the file | It can be incomplete again, and its letter disappears until it is complete |
| A page becomes easier, and a player already meets the condition | It is complete, without a title on the screen |
| A player clicks on the button many times | The notebook opens again, nothing else |
| The button is clicked in a crafting table | The notebook opens too, and the items left on the table go back to the inventory |
| A nest is won with a group | Each member still in the nest at the victory has it |
| A creature is killed by two players | It counts for the one of the last hit, as for the quests |
| The staff watches with `/mod`, or plays in creative mode | Nothing is recorded |
| The player enters a region by dying or by teleport | It counts: they were there |
| A name of note in the file is on no note | A warning at the start. The page cannot be completed until the note is placed |
| A region or a nest does not exist | The page never appears, or never becomes complete. Nothing checks it |
| MythicMobs or WGRegionEvents is missing | The pages that need it stay as they are, and the log says it |

## Tests

1. `Pages`: hidden, visible, each threshold, complete, for a guide, a creature and a place.
2. `NotebookFile`: each wrong value stops the start with its name.
3. The title of a complete page shows once, also after a new connection.
4. The button opens the notebook, and the item of the cursor goes back to the inventory.
5. Every line of the texts, in both languages, fits in 114 pixels, and every page in 14 lines.
6. Bots: read a named note, enter a region, open the notebook with the button, follow a link.

## Steps

1. Names of the notes and `NoteReadEvent` in `world`.
2. The module, with its file, its tables, the button and every kind of page.
3. The paper, the handwriting and the sketches in the resource pack.

The places wait for the regions of the new map: the file has none until then.

## Decisions of the review

- The notebook opens with the button of the recipes, and a complete page has no reward (Alexis, 2026-12-24).
- The guide is discovered like the rest, instead of being visible from the start (Alexis, 2026-12-24). A new player learns a rule when they
  meet it.
- Each nest has its page, see [ADR 0001](../adr/0001-nest-pages-tell-what-is-true-now.md) (Alexis, 2026-12-25).

## Open questions

1. **Paper for every book?** Proposed: yes, the notes of the map have the same old paper.
2. **When?** Proposed: after 6.0.0, with the new map, because the places and the notes depend on it.
