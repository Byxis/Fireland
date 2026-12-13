# RFC 0003: the item catalog

- Status: accepted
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
| `CustomItemProvider` | The items that only Fireland knows: the plans, the passes and the snow camouflage |
| `WeaponItemProvider` | The items of WeaponMechanics: weapons, ammunition, attachments, and also remedies, masks, armor, bags and food |
| `ItemFile` | Reads `items.yml` and refuses every mistake |
| `ItemGiver` | Checks that there is enough space, then gives |

An identifier is short and never changes: `ak74`, `magazine_ak74`, `antidote_syringe`. The name shown to the player can change
without breaking anything. It is translated by the resource pack, see [ADR 0009](../adr/0009-names-in-the-resource-pack.md).

### How an item is recognized

The items of Fireland carry their identifier in their hidden data, which an anvil cannot change. The items of WeaponMechanics
already carry its hidden data, so the provider reads it and nothing is added to them. See
[ADR 0008](../adr/0008-weaponmechanics-keeps-its-items.md).

```mermaid
flowchart LR
    modules["progression, trade,<br/>survival, faction"] --> catalog["<b>ItemCatalog</b>"]
    catalog --> custom["CustomItemProvider"]
    catalog --> weapon["WeaponItemProvider"]
    custom -- reads --> file[("items.yml")]
    weapon -- API --> mechanics["WeaponMechanics"]
```

### The file

`items.yml` gives an identifier and a category, such as `medicine` or `plan`, to every item. For an item of WeaponMechanics it
adds the title, and for an item of Fireland the material, the model number and the stack size. It replaces the `items` table,
whose 273 rows were used once to write it.

Categories answer the questions of the other modules, for example "what does recycling a medicine give?". No code searches for a
word in a name any more.

## Edge cases

| Case | What happens |
|---|---|
| WeaponMechanics is missing or failed to start | The plugin starts, the log says it, and the weapons are refused before any payment |
| A mistake in `items.yml` or in a shop | The start stops, with the name of the file and the identifier |
| WeaponMechanics does not know a title | The log lists the items one minute after the start, and they are refused before any payment |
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

## Decided

1. **Items in a file instead of the database:** yes, like the other game values, so each change is in Git.
2. **The remedies, masks, armor, bags and food stay in WeaponMechanics.** It can change later, see ADR 0008.
3. **The names are translated by the resource pack**, see ADR 0009.
