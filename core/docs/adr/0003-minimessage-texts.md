# ADR 0003: MiniMessage texts in one file per language

- Status: accepted
- Date: 2026-12-13

## Context

Texts were written in French inside the code, with section sign color codes. The game must also exist in English, and changing
a text should not need a new version of the plugin.

## Decision

Write the texts in `messages_fr.yml` and `messages_en.yml`, in the MiniMessage format.

MiniMessage is the text format included in Paper. It uses readable tags:

| Before | MiniMessage |
|---|---|
| `§6Fireland` | `<gold>Fireland` |
| A JSON `tellraw` command for a link | `<click:open_url:'https://example.com'>Click here</click>` |
| `"Hello " + name` | `Hello <name>` |

## Other options

- **Section sign codes:** no link, no hover text, and Paper marks them as outdated.
- **Java property files:** made for translation, but harder to edit for an administrator than the YAML used everywhere else.

## Consequences

- No library is added, because Paper already contains it.
- The value of a variable must go through `Placeholder.unparsed`. Otherwise a player could add a link or a color to a message.
- French games read French, and every other language reads English.
