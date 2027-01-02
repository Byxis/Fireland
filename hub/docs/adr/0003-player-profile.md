# ADR 0003: the profile replaces the level and the bounties of the main menu

- Status: proposed
- Date: 2027-01-02

## Context

The levels, the nation, the faction and the bounties were in several places, and a player could not read anything about another one.
The achievements are abandoned, so there are no titles.

## Decision

- The main menu of the steward has a **profile** card, which replaces the one of the level, and a **survivors** card, which replaces
  the one of the bounties.
- A profile shows the head of the survivor, the level, the nation, the faction, the date of arrival and the bounty. The own profile
  leads to the levels, the nation, the faction and the survivors.
- The survivors are the connected players and the members of the faction of the reader, even disconnected.
- A bounty is offered from the profile of the target. The connected wanted players come first in the list, on a red tile, which
  replaces the separate list of bounties.
- `/profile [player]` opens the same menu, from anywhere. It only reads a survivor of the list.

## Other options

- Keep the menu of the bounties beside the profile: two places would list the players.
- List every known player: the list would grow without an end.

## Consequences

- A wanted player who is disconnected and not in the faction of the reader is not visible any more.
- The levels, the choice of the nation and the faction can be opened with `/profile`, not only near the steward.
- A hidden player is shown as absent.
