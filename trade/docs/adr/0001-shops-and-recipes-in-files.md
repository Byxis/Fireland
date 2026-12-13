# ADR 0001: shops and recipes in files

- Status: proposed, accepted with [RFC 0001](../rfc/0001-trade-module.md)
- Date: 2026-12-13

## Context

The 257 articles and the 141 recipes are in the database. Nothing links them to an item: some articles have no item, and some
recipes neither. These mistakes are only seen when a player clicks.

## Decision

The shops and the recipes are in YAML files, and the start of the plugin checks that every item exists.

## Other options

- **Stay in the database, with foreign keys:** the links are checked, but a change of price leaves no trace and cannot be tested
  before it reaches the players.
- **A menu to edit the prices in game:** comfortable, but it is a feature of its own. It can come later and write the same files.

## Consequences

- Each change of price is in Git, with its date. The statistics can then be compared before and after.
- The local files and the server files must be kept equal. A change made directly on the server is not in Git.
- The current tables are used once to write the first files.
