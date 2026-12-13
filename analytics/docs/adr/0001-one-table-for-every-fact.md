# ADR 0001: one table for every fact

- Status: proposed, accepted with [RFC 0001](../rfc/0001-analytics-module.md)
- Date: 2026-12-13

## Context

Today the statistics hold deaths, kills and opened chests. Balancing the game needs more: prices, rewards of the essaims, money
earned and spent. Each of these arrives with its own module, over several months.

## Decision

Every fact goes into one table, with a type, an optional subject and an optional amount.

## Other options

- **One table for each kind of fact:** exact columns, but a new script, a new query and a new command each time.
- **A JSON column for the details:** accepts anything, but the rankings are slower and nothing checks the content.
- **An external tool, such as Grafana or Plan:** better charts, but one more service to run. Such a tool can still read this
  table later.

## Consequences

- A new kind of fact is one line in an enum and one call. `/stats top` and the heatmaps work with it at once.
- A fact has one subject and one amount only. If a question needs more, that module gets its own table.
- The table grows fast, so the two years limit and the indexes are part of the first version.
