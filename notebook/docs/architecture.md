# Architecture of notebook

The components of the module, with the [C4 model](https://c4model.com). The other modules are in the
[architecture of the plugin](../../docs/architecture.md).

```mermaid
flowchart TD
    player(["<b>Player</b><br/>[Person]"]):::outside
    game["<b>Paper, MythicMobs, WGRegionEvents</b><br/>[External systems]<br/>Kills, regions, effects, clicks"]:::outside
    nest["<b>nest</b><br/>[Container]<br/>Announces a start and a victory,<br/>tells where a player stands"]:::outside
    world["<b>world</b><br/>[Container]<br/>Announces a reading, gives the notes"]:::outside
    files[("<b>Configuration files</b>")]:::outside
    core["<b>core</b><br/>[Container]<br/>Sessions, saved in MariaDB"]:::outside
    subgraph module ["notebook [Container]"]
        listeners["<b>Fact, creature and region listeners</b><br/>[Component]<br/>Turn the events into facts"]:::inside
        button["<b>RecipeButtonListener</b><br/>[Component]<br/>The button of the inventory"]:::inside
        notebooks["<b>Notebooks</b><br/>[Component]<br/>Keeps the facts"]:::inside
        announcer["<b>NotebookAnnouncer</b><br/>[Component]<br/>Tells what is new"]:::inside
        pages["<b>Pages</b><br/>[Component]<br/>What is known and complete, without Paper"]:::inside
        progress["<b>Progress</b><br/>[Component]<br/>All that is stored for a player"]:::inside
        book["<b>NotebookOpener, NotebookBook</b><br/>[Component]<br/>Write the book and show it"]:::inside
    end

    game --> listeners
    nest --> listeners
    world --> listeners
    listeners --> notebooks
    notebooks --> progress
    notebooks -- Asks what changed --> pages
    notebooks --> announcer
    player -- Clicks --> button
    button --> book
    book --> notebooks
    book --> pages
    book -- Reads a paper --> world
    book -- Asks for the waits and the groups --> nest
    progress -- Is a session of --> core
    files -- Are read at the start by --> pages

    classDef inside fill:#1168bd,stroke:#0b4884,color:#fff
    classDef outside fill:#6b6b6b,stroke:#4d4d4d,color:#fff
```
