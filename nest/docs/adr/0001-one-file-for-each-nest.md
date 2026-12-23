# ADR 0001: one file for each nest

- Status: proposed, accepted with [RFC 0001](../rfc/0001-nest-module.md)
- Date: 2026-12-23

## Context

`essaim.yml` holds 13 nests and 295 waves in 4,067 lines. The plugin rewrites it for each command of the staff, and once for
each nest at every save of the world, only to note which nests are open. A change made by hand while the server runs is
therefore lost.

A nest also takes days to build in the game. During that time its file is incomplete, and this is normal. The other modules stop
the start of the plugin at the first mistake in a file, which would close the whole server for one unfinished nest.

## Decision

Each nest is one file, `nests/<name>.yml`. The plugin writes it only when a command of the staff changes this nest. The groups
in progress are never written in it.

A nest with a mistake stays closed, and the log and `/essaim info <nest>` list everything that is missing or wrong. The others
open normally. A file that is not valid YAML follows the same rule.

## Other options

- **Keep one file:** nothing to convert, but each command rewrites the 13 nests, and a mistake in one can prevent reading all of
  them.
- **The database:** safe to change in the game, but a change leaves no trace in Git and cannot be prepared outside the server.
- **Stop the start at the first mistake**, like the other modules: simple, but a nest under construction would block the server.

## Consequences

- A change of one nest is easy to read in Git, and one nest can be copied from the test server to the real one.
- A nest closed by mistake is only visible to the staff in the log, so the start ends with one line that counts the open and the
  closed nests.
- A nest changed in the game on the server must be copied back into Git by hand.
- `essaim.yml` is converted once. The version of the server is the reference, because it contains nests that the repository does
  not have.
