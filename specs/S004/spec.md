# S004 Nazar ki rekha aur aad

## Why
Hiding only works if walls, height and darkness truly block eyes and bullets. The player must be able to trust that what covers him on screen covers him in the rules.

## Stories
1. As a player, I want to be unseen when I crouch behind a low wall so that hiding works.
2. As a player, I want stone to stop bullets so that I can plan where to stand.
3. As a player, I want night and fog to shorten sight so that weather changes how I move.

## Success
- Tests show low cover hides a crouched man and high cover a standing one.
- Stone and sandbags stop every weapon.
- Sight range changes with clear, fog, night and blizzard.
- A debug picture shows cones and blocked rays.
- The crowd step stays under 4 ms.

## Not in this phase
- No enemy awareness or hearing yet; phase 11 does that.
- No shooting.
- No smoke; phase 38 adds it.

## Scorecard criteria this phase delivers
B7.1, C3.4, D8.3, E1.1, E8.1 (text in docs/v2/SCORECARD.md)
