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
| `Protections` | The players that nothing can hurt for a moment, and what they are told |
| `Travels` | The teleports that ask a player to wait without moving, one at a time |
| `Place`, `BlockPlace` | A place or a block that can be saved, in a world that may not be loaded |
| `PlayerTime` | The time zone of the players |
| `DialogClick` | The button of a window that works once |
| `CommonMessage` | The texts of these helpers |

The components are drawn in the [architecture](docs/architecture.md).

## Name a player in a command

`CommandSupport.playerArgument()` suggests the connected players, and `findConnected` finds one. Both ask Paper if the sender can see
them: a hidden player is not suggested, and counts as not connected. The console sees everybody.

## Protect a player for a moment

```java
protections.start(player, Duration.ofSeconds(30));
```

- The player is told at the start, 15 seconds before the end, and at the end. When a player has two protections, the latest end wins.
- The protection also ends with the death, the disconnection, and the creative or spectator mode.
- `isProtected(player)` is for the rule of the fights, because a protected player must not hurt anyone.

The plugin creates one `Protections` and gives it to every module.

## Teleport a player after a wait

```java
travels.start(player, new Trip(destination, 10, () -> hasEnoughMoney(player), () -> pay(player)));
```

- The first function is called each second, then one last time just before the teleport. When it refuses, it tells the player why.
- The second one runs in the same tick as the teleport, and only if the game accepted it. Nothing has to be given back.
- The trip stops when the player moves by more than half a block, dies or disconnects. Turning the head changes nothing.
- A player in creative or spectator mode leaves at once.

The plugin creates one `Travels` and gives it to every module, so a player never waits for two trips.
