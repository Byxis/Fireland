# RFC 0001: the survivor's notebook

- Status: draft
- Date: 2026-12-24

## Goal

Each player has a notebook that fills itself while they play: the infected they kill, the places they discover, the notes they read.
A complete page gives a reward and a piece of the story of the island, written by Fyrelix.

It gives a reason to explore the new map and to read the notes, and it tells the story without a cutscene or a wall of text.

![The summary, a creature and a place](images/notebook-pages.png)

*Captured in the game, version 1.21.10, with a trial resource pack. The drawings are original. The sentences are examples.*

Left out:

- the achievements and the titles, planned for 6.5.0, see [Border with the achievements](#border-with-the-achievements);
- drawings or texts made by the players;
- the texts of the story, which Fyrelix writes. This document only gives them a place.

## In the game

### Opening the notebook

`/notebook`, or `/carnet`, and a button in the main menu. It opens like a book of Minecraft, with its sound and its pages to turn.
The game goes on behind it, so a player who reads outside takes a risk.

The notebook is not an item. It takes no slot, and it cannot be lost, sold, stolen or copied. A death changes nothing in it.

### Pages

| Page | Appears | Fills with | Complete when |
|---|---|---|---|
| Summary | Always | One line for each page, with a tick when it is complete. A click goes to the page | Never |
| Creature | At the first kill | A sketch, the number of kills, then a remark at each threshold | The last threshold is reached |
| Place | When the player enters its region | A sketch, a remark, the papers found there, the nest if there is one | Every paper is read, and the nest is won |
| Letter | When its page is complete | The text of Fyrelix | Never |
| Papers found | At the first named note | Every named note already read, to read it again | Never |

- An unknown page is a line `? ? ?` in the summary. It says that something is missing, never what.
- A remark still missing is an unreadable scribble. The player sees that there is more to learn, but not the number of kills needed.
- A discovery shows one line above the hotbar, with the sound of a pencil: "New page: the power plant". Nothing opens by itself.
- A complete page shows a title, once, and gives the reward at once.

### First pages

| Kind | Pages |
|---|---|
| Creatures | The eight of `experience.yml`: infected, screamer, infected dog, exploder, armored, vulture, Malabar, Chimera |
| Places | About eight, once the new map is final |

A rare creature asks for less: 100 kills for an infected, 3 for a Chimera. Each value is in the file.

### Reward

Proposed: 5 tokens for a page. A quest of the day gives 0 to 3 of them, and a page is won only once.

### Look

- The style stays the one of Minecraft: pixels of the size of the game, no blurred or realistic picture.
- The mood is a notebook of the field: pencil sketches, red pencil for what matters, tape, stains, letters slipped between two pages.
- The handwriting is an original pixel font, with the French accents.
- The new paper also replaces the one of every book of the game, so the notes found on the map look like old papers too.

### Border with the achievements

The achievements reward what a player does, such as 1000 kills without dying. The notebook rewards what a player learns. When both
exist, a kill counts in both, but the notebook only pays for a complete page. A complete notebook is a good achievement, with its title.

## Design

### Module

A new module `notebook`. It listens to facts and never asks the other modules for anything.

| Fact | Comes from |
|---|---|
| A creature is killed | `MythicMobDeathEvent`, as in `analytics` and `progression` |
| A player enters a region | `RegionEnteredEvent` of WGRegionEvents, as in `progression` |
| A note is read | `NoteReadEvent`, new, published by `world` |
| A nest is won | `ExpeditionWonEvent` of `nest` |

So `notebook` uses `core`, `common`, `economy`, `world` and `nest`, and only the class that starts the modules uses `notebook`.
The rules of the pages do not depend on Bukkit.

| Class | Role |
|---|---|
| `NotebookFile` | Reads the pages and their conditions. A mistake stops the start and names the wrong value |
| `Progress` | What a player knows: kills, places, notes, nests, paid pages. Immutable |
| `Pages` | From the file and a `Progress`: what is visible, what is complete. No Bukkit |
| `Notebooks` | Records a fact, announces a discovery, pays a complete page |
| `NotebookBook` | Turns the visible pages into a book |

### Names of the notes

Today a note is only known by its position. It receives an optional name, such as `plant-1`, written in the window of `/fnote`.
A note without a name works as today and never enters the notebook. A named note that is moved keeps its name, so it stays read.
Two notes can have the same name: they are two copies of one paper.

The notebook keeps the name, and `world` gives the text. A corrected text is therefore corrected in every notebook.

### Files

`notebook.yml` has the conditions, `notebook_fr.yml` and `notebook_en.yml` have the texts, like the quests.

```yaml
reward: { tokens: 5 }

pages:
  infected: { creature: Infecte, thresholds: [1, 25, 100], sketch: infected }
  power-plant: { region: centrale, notes: [plant-1, plant-2, plant-3], nest: centrale-nucleaire, sketch: power_plant }
```

The name of a page is stored for the players, so it never changes.

### Tables

| Table | Content |
|---|---|
| `notebook_kills` | Player, creature, number |
| `notebook_discoveries` | Player, kind (place, note, nest), name, date |
| `notebook_rewards` | Player, page, date |

They are a session of `core`, saved with the world. The tokens won are saved at the same moment
([ADR 0004 of economy](../../../economy/docs/adr/0004-won-tokens-are-saved-with-the-world.md)). A crash brings the page and its reward
back together: the reward is neither lost nor paid twice.

### Drawing a page

The page is the real book of the game, opened with `Player.openBook`. Each sketch is a character of a font in the resource pack, as for
the drawn menus. This was tried in the real game:

| Checked | Result |
|---|---|
| Sketch, handwriting and text on a drawing | Shown in the right order |
| Click on a line of the summary, or on a letter | Goes to the right page |
| Width of a page | 114 pixels. A longer line is cut and moves the rest down, so a test measures each line |
| Height of a page | 14 lines. The sketch takes 7 |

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
    record --> complete{"Page complete, and not paid?"}
    complete -- no --> hint["A line above the hotbar if something new is visible"]
    complete -- yes --> pay["Title, letter and tokens in the same tick"]
```

## Edge cases

| Case | What happens |
|---|---|
| A page changes in the file after being paid | It stays paid. The new content appears, without a second reward |
| A page is made easier, and a player already meets the condition | It is paid at their next connection |
| A nest is won with a group | Each member still in the nest at the victory has it |
| A creature is killed by two players | It counts for the one of the last hit, as for the quests |
| The staff watches with `/mod`, or plays in creative mode | Nothing is recorded |
| The player enters a region by dying or by teleport | It counts: they were there |
| A name of note in the file is on no note | A warning at the start. The page cannot be completed until the note is placed |
| A region or a nest does not exist | A warning at the start, as for the quests |
| MythicMobs or WGRegionEvents is missing | The pages that need it stay as they are, and the log says it |

## Tests

1. `Pages`: hidden, visible, each threshold, complete, for a creature and for a place.
2. `NotebookFile`: each wrong value stops the start with its name.
3. A complete page pays once, also after a new connection.
4. A crash before the save brings back the page and the tokens together.
5. Every line of the texts, in both languages, fits in 114 pixels, and every page in 14 lines.
6. Bots: read a named note, enter a region, open the notebook, follow a link.

## Steps

1. Names of the notes and `NoteReadEvent` in `world`.
2. The module, its file, its tables and the creatures.
3. The places, the papers and the nests.
4. The paper, the handwriting and the sketches in the resource pack.

The trial of the drawings is ready for step 4. The places wait for the regions of the new map.

## Open questions

1. **Command or item?** Proposed: a command and a button in the main menu. An item in the hand is more real, but it takes a slot, and it
   has to survive death, trade and chests.
2. **Reward?** Proposed: 5 tokens for a page.
3. **Paper for every book?** Proposed: yes, the notes of the map have the same old paper.
4. **When?** Proposed: after 6.0.0, with the new map, because the places and the notes depend on it.
