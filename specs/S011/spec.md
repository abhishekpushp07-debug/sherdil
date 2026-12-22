# S011 Dushman ki aankh aur kaan

## Why
The player can only hide if enemies see and hear by rules he can learn. Noticing takes time, and a noise sends them to the noise, not to him.

## Stories
1. As a player, I can duck behind a wall so that the sentry never sees me.
2. As a player, I get a moment to drop before a far enemy is sure of me.
3. As a player, I fire and move away, and they go where the shot was.

## Success
- npm run arena -- senses matches the design times within 0.07 s.
- Walls and high cover block every cone.
- Each action is heard only inside its radius.
- Foes remember the noise point, not the soldier.
- The debug picture shows cones, meters and rings.

## Not in this phase
- Enemies do not move or react yet (phase 12).
- No smoke, cloak or suppressor; later phases add them.

## Scorecard criteria this phase delivers
C1.1, C1.2, C1.3, C2.1, C2.2 (text in docs/v2/SCORECARD.md)
