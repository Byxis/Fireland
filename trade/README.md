# trade

The shops, the skins on sale, the workshop and the recycling. The module uses `economy` for the money and the tokens, `items`
for the items, `common` and `core`. It does not know `progression`: the plugin gives it the levels and the nations of the
players, and turns its events into quests and experience.

- Design: [RFC 0001, the trade module](docs/rfc/0001-trade-module.md)
- Diagrams: [architecture](docs/architecture.md)
- Decisions: [ADR 0001, shops and recipes in files](docs/adr/0001-shops-and-recipes-in-files.md) and
  [ADR 0002, the rotation of the skins is prepared in the game](docs/adr/0002-rotation-of-the-skins-in-the-game.md)

## Commands

| Command | Permission | What it does |
|---|---|---|
| `/shop` | `fireland.command.shop` | Lists the shops |
| `/shop <shop> [player]` | `fireland.command.shop` | Opens a shop, for the NPCs and the staff |
| `/workshop`, `/ws` | `fireland.command.workshop` | Opens the workshop |
| `/workshop open <player>` | `fireland.command.workshop` | Opens the workshop of a player, for the NPCs |
| `/workshop learn <player> <recipe\|all>` | `fireland.command.workshop.admin` | Teaches a recipe, or all of them |
| `/workshop forget <player> <recipe\|all>` | `fireland.command.workshop.admin` | Forgets a recipe and the items made with it |
| `/skins` | `fireland.skins.manage` | Opens the menu of the staff |

`fireland.shop.free` lets the staff take the items of a shop for free in creative mode.

## Files

The module writes them in the folder of the plugin when they are missing, and reads them at the start.

| File | Content |
|---|---|
| `shops.yml` | Each shop: its names in French and English, side, and its articles with their prices |
| `recipes.yml` | Each recipe: category, materials, duration |
| `recycling.yml` | What each category of item gives, with a small bonus for the better armors |

## Shops

A shop shows ten articles a page. A left click buys, a right click sells one, and Shift with a right click sells up to 64.
The prices are whole numbers. A shop of a nation changes them with the nation of the player. A shop whose level the player
has not reached does not open.

A purchase with money is saved with the world, like the item it gives. A permission bought with tokens, such as a skin or a
familiar, is written before the payment and given once it is paid, so a crash between the two only delays it.

## Workshop

The bench shows the items in progress, as many as the rank of the player allows. A recipe is made with its plan in the
inventory, or without once it is learned. A player learns a plan after making enough items of its category, broken ones
included. An item breaks with a chance of 10 % when it is taken, unless a token sped it up. Only the items that do not break
count for the quests. The crafts are saved with the world.

The bench also repairs the weapons, firearms and melee weapons, one at a time. The menu lists those that the player carries and
that are worn. The price is a quarter of the scraps of their craft, in proportion to their wear, rounded up: a weapon that costs 145
scraps and is worn by 40 % costs 15 scraps. A weapon without a recipe counts as 150 scraps for a firearm and 40 for a melee
weapon. The wear is the one that the damage bar of the item shows.

## Recycling

The player puts items in the chest of the recycler and closes it. A weapon asks for a confirmation. What gives nothing, and
everything when the inventory is full, goes back to the player. A material that the recycler gives, such as medicine, gives
nothing itself, so it cannot be recycled into more of itself.

## Rotation of the skins

The menu has two views. Under each skin, a green or a gray pane tells whether it is chosen:

- **Skins on sale:** every skin of the shop `skin` in `shops.yml`. A click puts it on sale or withdraws it, at once.
- **Next rotation:** a click adds a skin or takes it out. The clock chooses the date, first tomorrow at 18:00. A left click adds a day, a
  right click removes one, and with Shift it is an hour. The dates are in the time of Paris.

At the date, the skins of the next rotation replace all the ones on sale, within 10 seconds. A change made in the menu reaches the shop at once. If the server was off, this happens at
the start. Then a new rotation can be prepared. A rotation with a date has at least one skin.

A player who paid receives the skin, even if the staff withdraws it at the same moment. A click on a skin that is not on sale any
more is refused, nothing is paid, and the shop shows its new content.
