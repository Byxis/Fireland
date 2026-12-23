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
| `CommonMessage` | The texts of these helpers |
