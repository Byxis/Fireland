# ADR 0004: the tokens won in the game are saved with the world

- Status: accepted, completes [ADR 0001](0001-tokens-are-paid-in-the-database.md)
- Date: 2026-12-14

## Context

A quest, a level, a zone or an essaim gives tokens, experience and money. The experience and the money are saved with the world.
Tokens saved at once would survive a crash that undoes the quest, so the player could win them again.

## Decision

`Tokens.give` keeps the gift in memory, and the save of the world writes it with its invoice. The balance that is shown counts
it at once. The purchases, the refunds and the changes made by the staff, the votes and the shop of the website are still written
at once. Before one of them, the gifts of this player are written too, so the database still decides alone and the balance
never goes below zero by a payment.

## Other options

- **Keep the gifts until the next save in every case:** a player could not spend what they just won.
- **Save the whole player before each payment:** it would split the save of this player from the one of the world.

## Consequences

- After a crash, the tokens and the quests go back to the same moment.
- A player who wins tokens, pays at once, and meets a crash before the next save keeps these tokens and can do the quest again.
- The payments of the workshop stay immediate, because the crafts are still written at once. Both will wait for the world when
  the crafts move to the sessions.
