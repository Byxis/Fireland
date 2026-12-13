# ADR 0001: WeaponMechanics keeps its items

- Status: accepted with [RFC 0001](../rfc/0001-item-catalog.md)
- Date: 2026-12-13

## Context

The first design moved the remedies, the masks and the scrap to a file of Fireland. WeaponMechanics already describes them, with
the armor, the bags and the food. In the loot tables of PhatLoots, 273 items already carry its hidden title.

## Decision

Fireland does not describe again what WeaponMechanics describes. `items.yml` only links an identifier to its title. Fireland
describes the few items that WeaponMechanics does not know, such as the plans.

## Other options

- **Move everything to Fireland:** one source, but the items already in the loot tables would not be recognized, and the files of
  WeaponMechanics would still hold the weapons.

## Consequences

- The loot that comes from WeaponMechanics is recognized without any change.
- The look of a remedy is changed in the files of WeaponMechanics, and what it does in `survival`.
- Moving an item later is a change of one line in `items.yml`, because the other modules only know its identifier.
- About 150 items of the loot tables are not recognized, such as the plans. They are [converted once](../../../docs/upgrade.md)
  before the reopening.
