# RFC 0001: the trade module

- Status: accepted
- Date: 2026-12-13

## Goal

Everything that turns money or materials into items, and back. The rules and the prices are the ones decided in the features
document. The main promise is that nobody pays without receiving, and nobody receives twice.

This module needs the [item catalog](../../../items/README.md). Left out: new prices. They will change with the statistics.

## Design

### Services

| Service | Role |
|---|---|
| `Shops` | Opens a shop, buys and sells |
| `PriceCalculator` | The price for one player: nation, rank, kind of shop. Pure calculation |
| `Workshop` | Starts an item, gives it when it is ready, learns the recipes |
| `Recycler` | Turns items into materials |

### Buying

```mermaid
flowchart TD
    click["Click"] --> right{"Level and shop allowed?"}
    right -- no --> refuse["Refused, with the reason"]
    right -- yes --> space{"Enough space?"}
    space -- no --> refuse
    space -- yes --> pay{"Payment accepted?"}
    pay -- no --> refuse
    pay -- yes --> give["Item given"]
    give --> facts["Quest, statistics"]
```

The space is checked before the payment, and the item is created by the catalog, without any command. If the creation still fails,
the money is given back.

Selling works the other way: the items are removed first, they are counted, and only that number is paid.

### Workshop

An item in progress has a start date and an end date in the database, so it continues while the server is off. It has its own
number. Two items started in the same second are therefore both accepted, if the limit allows it.

The chance to break is drawn when the player takes the item. A token removes ten minutes and the risk.

An item made counts once, when it is taken. It is then given to the quests and to the learning of the recipe.

### Repair

The workshop repairs the worn weapons of the inventory, firearms and melee weapons, one at a time. The price is a quarter of the
scraps of the craft, in proportion to the wear, rounded up. A weapon without a recipe counts as 150 scraps for a firearm and 40
for a melee weapon. The repair kit stays the way to repair every weapon at once.

### Files

| File | Content |
|---|---|
| `shops.yml` | Each shop: side, level, currency, and its articles with their prices |
| `recipes.yml` | Each recipe: category, materials, duration |
| `recycling.yml` | What each category of item gives, with a small bonus for the better armors |

A new material is one line in `items.yml`, then usable in both `recipes.yml` and `recycling.yml`. See
[ADR 0001](../adr/0001-shops-and-recipes-in-files.md).

### Tables

| Table | Content |
|---|---|
| `trade_crafts` | Items in progress: number, player, recipe, start, end, protected or not |
| `trade_recipes` | How many times each player made a recipe, and whether it is known |

The skins and the familiars paid with tokens stay permissions of LuckPerms, so they survive the reset.

### Events

`ItemBoughtEvent`, `ItemSoldEvent`, `ItemCraftedEvent` and `ItemRecycledEvent`.

### Commands

| Command | Who | What it does |
|---|---|---|
| `/shop` | Administrators | Lists the shops |
| `/shop <shop> [player]` | Administrators and the NPCs | Opens a shop |
| `/workshop` | Administrators | Opens the workshop anywhere |
| `/workshop learn or forget <player> <recipe>` | Administrators | Changes the known recipes |

## Edge cases

| Case | What happens |
|---|---|
| A full inventory when buying | Refused before the payment |
| Two piles of 40 and 30 sold with the shift key | At most 64 are removed, and exactly that number is paid |
| A pile of 64 sold with the shift key | Sold |
| A renamed item is sold | It is recognized by its identifier |
| A loaded or damaged weapon is sold | Same price as today |
| The price changes while the menu is open | The price is calculated again at the click. If it is higher, the menu refreshes and nothing is paid |
| A player buys a skin they own | Refused, nothing is paid |
| A discount on tokens, a pass or a familiar | Never |
| A recipe without enough medicine | Refused |
| The plan is given away during the work | The work continues, because the plan was checked at the start |
| The item breaks | A clear message and an updated menu. The materials are lost |
| The inventory is full when the item is ready | A message, and the item waits |
| A recipe is removed from the file during the work | The materials are given back |
| The recycling menu closes, or the player leaves | The items that were not recycled are given back |
| No space for the materials | Refused before anything is destroyed |
| A weapon is put in the recycling | A window asks for a confirmation |
| Creative mode | Free, for administrators only |

## Tests

Written before the code:

- **Prices:** each side and each rank, without rounding in favor of anyone, and no article sold above 80 % of its price.
- **Buying and selling:** every refusal leaves the money and the items unchanged.
- **Workshop:** the limit, the end of the work with a fake clock, the break, and the learning at the exact number.
- **Recycling:** the minimum and the maximum of each category, and no space.
- **Files:** every article and every recipe exists in the catalog.

## Open questions

1. **Shops and recipes in files** instead of the database. Proposed: yes.
2. **Four articles come from a plugin that is not installed any more** (`csp`): FMJ, Lunette de tir, Régulateur and Tournevis
   cruciforme. Proposed: remove them.
3. **Seven recipes have no item** in the database: AS VAL, IWI ACE53 and its magazine, the magazines of the M16 and the SVT-40,
   M16 A4, and the night vision goggles. Proposed: link them to their item if it exists in WeaponMechanics, or remove them.
