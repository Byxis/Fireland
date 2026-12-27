# ADR 0002: each sentence of a guide is lived

- Status: accepted
- Date: 2026-12-27

## Context

A page of the guide gave every sentence at once, so the notebook told rules that the player had not met, such as the distance of a
silencer before their first silenced shot. With several sentences to discover, the player also needs to see which page changed.

## Decision

- Each sentence of a guide is written by its own facts (Alexis, 2026-12-27). A page appears with its first sentence and is complete with all
  of them. The numbers stay in the sentences.
- A page with something new since the notebook was last opened has a small red "i" after its title in the summary. The next opening removes
  it (Alexis, 2026-12-27).
- What the game does not announce already is published as `PlayerDeedEvent`, in `common`, so no module depends on a new one.
- A fact of a deed has the kind `DEED`. The marks are kept in `notebook_news`, saved with the rest of the notebook.

## Other options

- One event class per deed, in the module that owns it: `notebook` would depend on `survival` and `faction` only to listen to them.
- One sentence after the other, in a fixed order: a player would read about the silencer before using one.

## Consequences

- What players already did stays stored. A sentence written by a fact that was already kept, such as the first thirst, is still there.
  The stealth page starts again, because nothing recorded how a player moved near an infected.
- A new deed is a value of `Deed`, whose name is stored and never changes.
