# ADR 0002: states shown as vanilla effects

- Status: accepted with this change
- Date: 2026-12-23

## Context

A player must see that they are thirsty, infected or injured. The game does not let a plugin create an effect. A thirsty player
must also be unable to sprint, as a hungry one.

## Decision

Each state uses a vanilla effect that the server does not need: Unluck for the thirst, Infested for the infection, Oozing for
the broken leg, and Luck for the vaccine, with the time left. The resource pack gives it its name and its icon. The plugin stops the silverfish and the slimes that the last two
spawn.

The game of the player decides alone when to sprint. While a thirsty player sprints, the plugin takes the speed bonus of the
sprint away, so they move at the speed of a walk. Their hunger bar keeps showing their real hunger.

## Other options

- **Icons in the action bar or the boss bar:** no vanilla effect to borrow, but they are not where players look for a state.
- **Stop the sprint from the server:** the game of the player starts it again at once.
- **Show a food level of 6 or less:** the game of the player then refuses to sprint by itself, but the hunger bar no longer shows
  the real hunger. It was tried first, and players read it as their food being tied to their water.
- **Lower the real hunger:** the thirst would starve the player.

## Consequences

- Without the resource pack, the player sees the vanilla names.
- Unluck also lowers the luck by one level, and Luck raises it by one, for fishing and random loot.
- Every Infested or Oozing effect stops spawning its creatures, wherever it comes from.
- The game stops an effect while its player is away, but the immunity goes on: the plugin corrects the time shown every five seconds.
- While thirsty, the game of the player still believes it sprints: the particles stay, and a sprinting jump goes a little
  further than a walking one.
