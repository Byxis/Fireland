# ADR 0003: items in their own module

- Status: accepted
- Date: 2026-12-13

## Context

The catalog was first written in `core`. It brought the notions of weapon, plan and remedy there, and WeaponMechanics too. But
`core` has no game rule, and some modules that use it never need an item.

## Decision

The catalog is the module `items`. It uses `core`, and the modules that need an item use both.

## Other options

- **Keep it in `core`:** one module less, but every module would depend on WeaponMechanics through it.
- **Put it in `trade`:** `survival` would then depend on the shops to recognize a mask.

## Consequences

- `core` stays free of game rules and of WeaponMechanics.
- A module that only needs to name an item, such as `analytics`, can receive a function instead of the whole catalog.
