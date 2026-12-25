# core

The tools that every module uses: database, messages, commands, player data, menus,
permissions and events. This module has no game rule and does not
know any other module.

- [Architecture](docs/architecture.md)
- Design:
  - [RFC 0001, the core module](docs/rfc/0001-core-module.md)
  - [RFC 0002, sessions, menus, permissions and events](docs/rfc/0002-sessions-menus-permissions-events.md)
- Decisions:
  - [ADR 0001, MariaDB only](docs/adr/0001-mariadb-only.md)
  - [ADR 0002, our own migration runner](docs/adr/0002-own-migration-runner.md)
  - [ADR 0003, MiniMessage texts in one file per language](docs/adr/0003-minimessage-texts.md)
  - [ADR 0004, Brigadier commands](docs/adr/0004-brigadier-commands.md)
  - [ADR 0005, known players in memory](docs/adr/0005-known-players-in-memory.md)
  - [ADR 0006, tests on a real MariaDB](docs/adr/0006-tests-on-a-real-mariadb.md)
  - [ADR 0007, events between modules](docs/adr/0007-events-between-modules.md)
  - [ADR 0008, save the players with the world](docs/adr/0008-save-the-players-with-the-world.md)
  - [ADR 0010, one save for everyone](docs/adr/0010-one-save-for-everyone.md)
  - [ADR 0009, announce the save with an event](docs/adr/0009-announce-the-save-with-an-event.md)
  - [ADR 0011, save what the players hold](docs/adr/0011-save-what-the-players-hold.md)

## How to

### Add a text

1. Add the text to `messages_fr.yml` and `messages_en.yml`.
2. Add its key to the enum of the module that implements `MessageKey`.
3. Send it: `messages.success(player, EconomyMessage.TOKENS_RECEIVED, Placeholder.unparsed("amount", "50"))`.

For a text that is not in these files, `messages.languageOf(player)` gives the language of the player: the one they chose, or else the
one of their game. Never read `player.locale()` for that.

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

The store loads before the player enters, and saves with the world and when they leave. Other data joins the same
save by listening to `PlayerDataSaveEvent`: always save everything, never a part. Paper sends no event to a plugin that stops,
so save this data in the `stop` of the module too.

### Create a menu

```java
Menu menu = new Menu(messages.text(player, ShopMessage.TITLE), 3);
menu.set(13, new MenuButton(MenuIcon.of(Material.EMERALD, name), click -> shop.buy(click.player(), item)));
layout.apply(menu, player);
menu.open(player);
```

`MenuLayout` fills the last row. A player with the resource pack sees the menu drawn on a panel, see
[ADR 0012](docs/adr/0012-menus-drawn-by-the-resource-pack.md). `MenuModel` has the looks of the common buttons. A menu with its own
drawing has cards over several slots, see [ADR 0013](docs/adr/0013-cards-drawn-over-several-slots.md). The service checks the price and the rights again, because a menu protects nothing.

`MenuPages` cuts a long list into pages and adds the arrows between them, after `MenuLayout`:

```java
MenuPages pages = new MenuPages(messages, 45);
List<Item> shown = pages.shown(items, page);
pages.addArrows(menu, player, page, pages.hasNext(items.size(), page), this::open);
```

`MenuIcon.head` is the icon with the head of a player.

The player can sort their inventory while the menu is open, see [ADR 0014](docs/adr/0014-sort-the-inventory-under-a-menu.md). So never
remember the slot of an item of the player when the menu opens: look for the item again at the click.

### Add a permission

List it in the enum of the module that implements `PermissionNode`. `PermissionRegistrar.register` declares the permissions of
every module in one call, and creates the `admin` ones.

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
