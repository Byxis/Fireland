# core

The tools that every module uses: database, messages, commands, player data, menus,
permissions, events and items. This module has no game rule and does not
know any other module.

- [Architecture](docs/architecture.md)
- Design:
  - [RFC 0001, the core module](docs/rfc/0001-core-module.md)
  - [RFC 0002, sessions, menus, permissions and events](docs/rfc/0002-sessions-menus-permissions-events.md)
  - [RFC 0003, the item catalog](docs/rfc/0003-item-catalog.md)
- Decisions:
  - [ADR 0001, MariaDB only](docs/adr/0001-mariadb-only.md)
  - [ADR 0002, our own migration runner](docs/adr/0002-own-migration-runner.md)
  - [ADR 0003, MiniMessage texts in one file per language](docs/adr/0003-minimessage-texts.md)
  - [ADR 0004, Brigadier commands](docs/adr/0004-brigadier-commands.md)
  - [ADR 0005, known players in memory](docs/adr/0005-known-players-in-memory.md)
  - [ADR 0006, tests on a real MariaDB](docs/adr/0006-tests-on-a-real-mariadb.md)
  - [ADR 0007, events between modules](docs/adr/0007-events-between-modules.md)
  - [ADR 0008, WeaponMechanics keeps its items](docs/adr/0008-weaponmechanics-keeps-its-items.md)
  - [ADR 0009, names of items in the resource pack](docs/adr/0009-names-in-the-resource-pack.md)

## How to

### Add a text

1. Add the text to `messages_fr.yml` and `messages_en.yml`.
2. Add its key to the enum of the module that implements `MessageKey`.
3. Send it: `messages.success(player, EconomyMessage.TOKENS_RECEIVED, Placeholder.unparsed("amount", "50"))`.

### Change the tables

1. Add a numbered script in `src/main/resources/db/<module>/`, for example `002_add_language.sql`.
2. Add its name at the end of the list of the module, like `CoreSchema` does.

Never edit a script that was already released: servers that applied it will not run it again.

### Add a command

Write a class that implements `CommandProvider`, then pass it to `CommandRegistrar.register` while the plugin starts.

### Find a player

`PlayerDirectory.findByName` and `find` work for any player who joined once, connected or not, and never block.

### Keep data for each player

1. Write an immutable record, and a `PlayerDataRepository` that loads and saves it.
2. Add it when the plugin starts: `SessionStore<Wallet> wallets = sessions.add(new WalletRepository(database))`.
3. Read with `wallets.find(uuid)`, and change with `wallets.update(uuid, wallet -> wallet.add(50))`.

The store loads before the player enters, and saves every five minutes and when they leave.

### Create a menu

```java
Menu menu = new Menu(messages.text(player, ShopMessage.TITLE), 3);
menu.set(13, new MenuButton(MenuIcon.of(Material.EMERALD, name), click -> shop.buy(click.player(), item)));
layout.apply(menu, player);
menu.open(player);
```

`MenuLayout` fills the last row. The service checks the price and the rights again, because a menu protects nothing.

### Add a permission

List it in the enum of the module that implements `PermissionNode`. `PermissionRegistrar.register` declares the permissions of
every module in one call, and creates the `admin` ones.

### Add an item

1. Add it to `items.yml`. For an item of WeaponMechanics, write its title. Otherwise, write its material and its name.
2. If Fireland describes it, add its name to both files of [resource-pack](../resource-pack/README.md).

### Give an item

```java
Optional<ItemStack> item = catalog.create("antidote_syringe", 2);
if (item.isEmpty() || !ItemGiver.hasSpace(player.getInventory(), List.of(item.get())))
{
    return;
}
```

Create it and check the space before the payment, then call `ItemGiver.give`. `catalog.identify(item)` gives the identifier of an
item in hand, even renamed or damaged.

### Announce an event

Give an `EventPublisher` to the service, and publish after the change succeeded. In a test, use `RecordingEventPublisher`.

## Tests

```sh
./gradlew :core:test
```

Docker must be running, because the tests use a real MariaDB. The coverage report is written to
`core/build/reports/jacoco/test/html/index.html`.

Other modules can use `TestDatabase`, `TestMessages` and `RecordingEventPublisher` in their own tests:

```kotlin
testImplementation(testFixtures(project(":core")))
```
