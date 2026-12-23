# common

Small helpers that several modules need and that depend on the game: for example the argument of a command that names a
player. This module only uses `core`.

`core` stays free of the rules of the game, and a module never uses another one only for a helper. Something belongs here
once two modules need it, not before.

| Class | What it does |
|---|---|
| `CommandSupport` | The name of a player in a command, the permissions, and the commands that the console cannot use |
| `Placeholders` | A number in a text |
| `FileSection` | A configuration file whose values are checked, and whose mistakes stop the start |
| `DatabaseWorker` | The thread that uses the database for a module, and brings the answers back to the main thread |
| `Travels` | The teleports that ask a player to wait without moving, one at a time |
| `CommonMessage` | The texts of these helpers |

The components are drawn in the [architecture](docs/architecture.md).

## Teleport a player after a wait

```java
travels.start(player, new Trip(destination, 10, () -> hasEnoughMoney(player), () -> pay(player)));
```

- The first function is called each second, then one last time just before the teleport. When it refuses, it tells the player why.
- The second one runs in the same tick as the teleport, and only if the game accepted it. Nothing has to be given back.
- The trip stops when the player moves by more than half a block, dies or disconnects. Turning the head changes nothing.
- A player in creative or spectator mode leaves at once.

The plugin creates one `Travels` and gives it to every module, so a player never waits for two trips.
