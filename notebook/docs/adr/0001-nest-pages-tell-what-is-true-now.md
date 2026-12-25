# ADR 0001: the page of a nest tells what is true now

- Status: accepted
- Date: 2026-12-25

## Context

A player wants to know which nests they can enter, and where tokens can be won again. Two waits follow a victory: one hour before the
same nest opens again for them, and seven days before it gives them tokens again. Between the two, only the chests are worth the trip.

The rest of the notebook tells the past, from the facts kept for each player.

## Decision

Each nest has a page in the notebook (Alexis, 2026-12-25).

- It appears at the start of the first expedition, and it is complete with the first victory. These are two facts, kept like the others.
- Its sentences are written when the book opens, from `NestStatuses` of `nest`, and never kept. They come in the same order on every page:
  the boss, the tokens, the entrance.
- In the summary, the name of a nest is crossed out during the first wait. During the second one, the symbol of the tokens and the days
  left follow the name.
- The difficulty is not shown. The sentences sound like the notes of a survivor, not like the labels of a menu.

`notebook` therefore calls `nest`, which it already used for its events. `nest` knows nothing of the notebook.

## Other options

- Keep the end of each wait in the notebook: the same fact would be stored twice, and a change of the settings would be ignored.
- Announce each change of a nest with an event: the book is only written when a player opens it, so a question is enough.

## Consequences

- An open book does not change. The player opens it again to see if the group has left.
- A nest of `notebook.yml` that does not exist never appears. A nest with a mistake in its file is written as closed.
- The title is the only text of a nest in `notebook_fr.yml` and `notebook_en.yml`. The sentences are messages of the plugin.
