# faction

The factions, their bunkers, the zones they capture and the bounties. This module uses `progression`, `economy`, `items`,
`common` and `core`.

The code is still in `src`, in the packages `faction.faction`, `faction.bunker`, `faction.zone` and `player.primes`.

- Design: [RFC 0001, the faction module](docs/rfc/0001-faction-module.md), a draft
- Decisions:
  - [ADR 0001, the factions are saved with the world](docs/adr/0001-factions-are-saved-with-the-world.md), proposed
  - [ADR 0002, the bunkers share one world](docs/adr/0002-bunkers-share-one-world.md), proposed
