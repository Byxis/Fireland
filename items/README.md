# items

Every item of the game, by its identifier: create it, recognize it and give it. This module only uses `core`.

- [Architecture](docs/architecture.md)
- Design: [RFC 0001, the item catalog](docs/rfc/0001-item-catalog.md)
- Decisions:
  - [ADR 0001, WeaponMechanics keeps its items](docs/adr/0001-weaponmechanics-keeps-its-items.md)
  - [ADR 0002, names of items in the resource pack](docs/adr/0002-names-in-the-resource-pack.md)
  - [ADR 0003, items in their own module](docs/adr/0003-items-in-their-own-module.md)

## Add an item

1. Add it to `items.yml`. For an item of WeaponMechanics, write its title. Otherwise, write its material and its name.
2. If Fireland describes it, add its name to both files of [resource-pack](../resource-pack/README.md).

## Give an item

```java
Optional<ItemStack> item = catalog.create("antidote_syringe", 2);
if (item.isEmpty() || !ItemGiver.hasSpace(player.getInventory(), List.of(item.get())))
{
    return;
}
```

Create it and check the space before the payment, then call `ItemGiver.give`. `catalog.identify(item)` gives the identifier of an
item in hand, even renamed or damaged.

## Commands

| Command | Permission |
|---|---|
| `/items give <player> <item> [amount]` | `fireland.item.give` |
| `/items convert-loots` | `fireland.item.convert` |

`give` takes any identifier of `items.yml`, weapons and ammunition included, and refuses when the inventory of the player has
no room.

`convert-loots` converts the old items of PhatLoots, see [Upgrade to version 6](../docs/upgrade.md).

## Looted chests

PhatLoots writes once a day which chests were looted. This module makes it write them with every save of the players, so a crash
never lets somebody loot a chest again and keep what it gave.

## Tests

```sh
./gradlew :items:test
```

They need neither Docker nor WeaponMechanics. The real WeaponMechanics is checked one minute after each start of a server: the log
lists the items that do not work.
