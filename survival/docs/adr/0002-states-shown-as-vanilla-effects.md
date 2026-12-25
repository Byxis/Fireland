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

The game of the player decides alone when to sprint, and refuses with a food level of 6 or less. The server therefore sends such
a level to a thirsty player at every tick, without changing their real hunger.

## Other options

- **Icons in the action bar or the boss bar:** no vanilla effect to borrow, but they are not where players look for a state.
- **Stop the sprint from the server:** the game of the player starts it again at once.
- **Cancel the speed of the sprint:** the hunger bar stays right, but the screen still shows a sprint at walking speed.
- **Lower the real hunger:** the thirst would starve the player.

## Consequences

- Without the resource pack, the player sees the vanilla names.
- Unluck also lowers the luck by one level, and Luck raises it by one, for fishing and random loot.
- Every Infested or Oozing effect stops spawning its creatures, wherever it comes from.
- The game stops an effect while its player is away, but the immunity goes on: the plugin corrects the time shown every five seconds.
- While thirsty, the hunger bar does not show the real hunger.
