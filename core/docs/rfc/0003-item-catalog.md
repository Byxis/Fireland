# RFC 0003: the item catalog

- Status: draft, accepted when its pull request is merged
- Date: 2026-12-13

## Goal

One place knows every item of the game: its name, how to create it, and how to recognize it. `progression` needs it for the
rewards, `trade` for the shops and the workshop, `survival` for the remedies and `faction` for the bunkers.

Today an item is a command, such as `wm give Player colt`, and it is recognized by the name shown on it. A renamed sheet of paper
can therefore be a plan, and a command that fails takes the money without giving anything.

Left out: the backpacks and their content, which belong to `survival`.

## Design

### Classes

| Class | Role |
|---|---|
| `ItemCatalog` | Finds an item by its identifier, and gives the identifier of an item in hand |
| `ItemProvider` | One source of items. Creates and recognizes them |
| `CustomItemProvider` | The items of Fireland: remedies, plans, scrap, masks |
| `WeaponItemProvider` | The weapons, the ammunition and the attachments |
| `ItemGiver` | Checks that there is enough space, then gives |

An identifier is short and never changes: `ak47`, `ammo_ak47`, `syringe`. The name shown to the player is a text in two
languages, so it can change without breaking anything.

### How an item is recognized

The items of Fireland carry their identifier in their hidden data, which an anvil cannot change. The weapons already carry the
hidden data of WeaponMechanics, so the provider reads it and nothing is added to them.

```mermaid
flowchart LR
    modules["progression, trade,<br/>survival, faction"] --> catalog["<b>ItemCatalog</b>"]
    catalog --> custom["CustomItemProvider"]
    catalog --> weapon["WeaponItemProvider"]
    custom -- reads --> file[("items.yml")]
    weapon -- API --> mechanics["WeaponMechanics"]
```

### The file

`items.yml` lists the items of Fireland with their material, their model number, their stack size and their category, such as
`medicine` or `plan`. It replaces the `items` table, whose 273 rows are used once to write it.

Categories answer the questions of the other modules, for example "what does recycling a medicine give?". No code searches for a
word in a name any more.

## Edge cases

| Case | What happens |
|---|---|
| WeaponMechanics is missing or failed to start | The plugin starts, the log says it, and the weapons are refused before any payment |
| An item of a file or a shop does not exist | The start stops, with the name of the file and the identifier |
| The inventory is full | `ItemGiver` refuses, so the caller has not paid yet |
| Half of the items would fit | Refused as a whole |
| A player renames an item with an anvil | It is still the same item |
| An item from before v6 | It has no identifier, so it is an ordinary object. The reset before the reopening removes them |
| An item is removed from the file | The ones that players own become ordinary objects, and the log says so once |

## Tests

Written before the code:

- **Recognition:** renamed, damaged, stacked, and imitated items.
- **Space:** a full inventory, partial stacks, and the stack sizes of the medicines.
- **File:** every kind of mistake, and the shipped file is valid.
- **Weapons:** a fake provider in the tests. The real one is checked on the Docker server with each identifier of the file.

## Open questions

1. **Items in a file instead of the database.** Proposed: yes, like the other game values, so each change is in Git.
