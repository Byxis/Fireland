# ADR 0002: names of items in the resource pack

- Status: accepted with [RFC 0001](../rfc/0001-item-catalog.md)
- Date: 2026-12-13

## Context

The texts are in French and in English. Paper can translate a message for each player, but not the name of an item. An item has
one name, whoever holds it.

## Decision

The name is a translation key, such as `item.fireland.plan_colt_1911`, and the resource pack holds the texts. The key carries the
French name, which is shown to a player without the resource pack.

## Other options

- **Write the name in the language of the player:** simple, but two equal items with two names do not stack.
- **Translate the packets with ProtocolLib:** works without the resource pack, but every update of Minecraft can break it.

## Consequences

- Each player reads the item in their language, and two equal items always stack.
- The files of [resource-pack](../../../resource-pack/README.md) must be copied to the resource pack when a name changes.
- The items of WeaponMechanics stay in French until their names use keys too, with the tag `<lang_or:key:'name'>` in its files.
