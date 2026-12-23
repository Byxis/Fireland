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
| `CommonMessage` | The texts of these helpers |

## Protect a player for a moment

```java
protections.start(player, Duration.ofSeconds(30));
```

- The player is told at the start, 15 seconds before the end, and at the end. When a player has two protections, the latest end wins.
- The protection also ends with the death, the disconnection, and the creative or spectator mode.
- `isProtected(player)` is for the rule of the fights, because a protected player must not hurt anyone.

The plugin creates one `Protections` and gives it to every module.
