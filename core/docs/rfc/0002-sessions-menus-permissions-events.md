# RFC 0002: sessions, menus, permissions and events

- Status: accepted
- Date: 2026-12-13

## Goal

Add the last tools that the first modules need:

- **Sessions:** the data of a player, loaded before they enter and saved when they leave.
- **Menus:** one way to build an inventory menu and to react to a click.
- **Permissions:** one list per module, known by the server and by LuckPerms.
- **Events:** a way for a module to announce a fact without knowing who reacts.

Left out: menus with several pages, dialogs and custom items. They arrive with the first module that uses them.

## Design

### Sessions

| Class | Role |
|---|---|
| `PlayerDataRepository<T>` | What a module provides: `load(uuid)` and `save(uuid, data)` |
| `SessionStore<T>` | The data of the players who are connected |
| `Sessions` | Creates the stores, and saves them all on one thread |
| `SessionListener` | Calls the sessions when a player joins or leaves |

`T` is an immutable record. A module changes it with `store.update(uuid, tokens -> tokens.add(50))`. A save therefore always
writes a complete state, even if the player does something at the same moment.

```mermaid
sequenceDiagram
    participant Paper
    participant Listener as SessionListener
    participant Store as SessionStore
    participant Repository as PlayerDataRepository

    Paper->>Listener: AsyncPlayerPreLoginEvent
    Listener->>Store: load(uuid)
    Store->>Repository: load(uuid)
    Repository-->>Store: data
    Note over Paper, Store: the player plays, everything is read from memory
    Paper->>Listener: PlayerQuitEvent
    Listener->>Store: leave(uuid)
    Store->>Repository: save(uuid, data), off the main thread
```

The design first used `PlayerConnectionCloseEvent`. Paper does not send it when a connection drops during the loading, and the
same player can have two connections for a moment. So a session now remembers that a player is expected, and an abandoned
connection is forgotten after ten minutes.

The changed sessions are also saved with the main world, and all of them when the server stops, see [ADR 0008](../adr/0008-save-the-players-with-the-world.md).

Tokens are bought with real money, so most of their changes do not wait: the `economy` module writes them to the database at
once. Only the tokens tied to an item, a quest or a craft wait for the world. The RFC of `economy` describes it.

### Menus

| Class | Role |
|---|---|
| `Menu` | A title, a size and its buttons. One object per player and per opening |
| `MenuButton` | An icon, and the action of a click |
| `MenuLayout` | The border, the back button and the close button, the same everywhere |
| `MenuListener` | The only listener of clicks, for every menu |

A menu is recognized by its object and never by its title. The texts come from `Messages`, in the language of the player.

### Permissions

Each module lists its permissions in an enum that implements `PermissionNode`: the name, who has it by default, and a short
description. `PermissionRegistrar` declares them when the plugin starts.

`fireland.<domain>.admin` gives every permission of its domain, and `fireland.admin` gives them all.

### Events

A module publishes a Bukkit event when something happened that others may react to. For example, `economy` announces
`TokensChangedEvent`, and the scoreboard refreshes itself. `economy` does not know that a scoreboard exists.

```mermaid
flowchart LR
    economy["<b>economy</b>"] -- publishes --> event(["TokensChangedEvent"])
    event -- reaches --> scoreboard["<b>plugin</b><br/>scoreboard"]
    event -- reaches --> quests["<b>progression</b><br/>quests"]
```

The rules:

1. The event belongs to the module that publishes it. Only modules allowed to use that module can listen to it.
2. Its name says what happened, in the past: `FactionCreatedEvent`, `PlayerInfectedEvent`.
3. It carries immutable data.
4. It is published on the main thread, after the change succeeded.
5. When the caller needs an answer, it calls the service instead. For example, paying is a call, because it can be refused.
6. An event can be cancelled only if another module really has to refuse the action. Its name then starts with `Pre`.

A service receives an `EventPublisher`, a one-method interface. The plugin gives it the event system of Paper, and a test gives
it a list, then checks what was published.

[ADR 0007](../adr/0007-events-between-modules.md) explains the choice.

## Edge cases

| Case | What happens |
|---|---|
| The data of a player cannot be loaded | The player is refused with a clear message. Otherwise they would play with empty data that could replace the real one |
| The player gives up, or is refused, after the loading | The data leaves the memory at the first save after ten minutes |
| A save fails | The data stays in memory, the error is logged, and the next save tries again |
| A player comes back before the end of their save | They get the data still in memory, which is the newest |
| The server stops | Every session is saved before the database closes |
| The server crashes | Everything goes back to the last save of the world, at most five minutes before. The tokens written at once are kept |
| A player moves an item into a menu, with a click, a drag, a number key or a double click | Nothing moves. They can still sort their own inventory, see [ADR 0014](../adr/0014-sort-the-inventory-under-a-menu.md) |
| A player connects twice | The new connection keeps the session when the old one closes |
| A player clicks very fast | The service checks again before it pays. The menu is never the protection |
| The plugin stops with menus open | They are closed |
| A listener of an event fails | Paper logs the error, and the other listeners still run |

## Tests

Written before the code:

- **Sessions:** every edge case above, with a repository in memory that can be slowed down or broken.
- **Permissions:** names follow the format, no duplicate, and `admin` contains its domain.
- **Events:** the publisher receives one event after a change, and none after a refusal.
- **Menus:** a click runs the right button, and every way of moving an item into the menu or out of it is refused.

Menus, permissions and the session listener need a server, so their tests use MockBukkit. It skips a test that needs something
it does not have, so the build fails when a test is skipped. Opening a menu with a real player stays a manual check.

## Decided

1. **A player whose data cannot be loaded is refused.** The other choice is to let them in with a risk of loss.
2. **Saves with the main world**, by default every five minutes. This replaces a separate timer, see
   [ADR 0008](../adr/0008-save-the-players-with-the-world.md).
