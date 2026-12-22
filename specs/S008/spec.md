# S008 Loot aur jhola

## Why
Looting is how the player survives: what to carry and what to leave. Ammo comes underfoot, so a fight never stops for a menu.

## Stories
1. As a player, I pick up ammo just by walking over it so that I never fumble mid-fight.
2. As a player, I swap guns with one tap so that a better gun is mine in a second.
3. As a player, I must choose what to carry so that a bigger pack matters.

## Success
- A take within 2.0 m moves an item in one tick.
- Carried weight never exceeds 75, 150, 200 or 270.
- Only ammo for a carried gun is taken without input, within 9 ticks.
- A full-slot swap drops the held gun with its rounds and attachments.
- The loot scenario runs, replays to the same fingerprint and stays within the step budget.

## Not in this phase
- No 3D item models (phase 18).
- No inventory screen or loot button (phases 19, 20).
- No containers or random loot (phase 45).

## Scorecard criteria this phase delivers
A1.1, A1.3, A1.4, A10.1, A10.2, A4.1, A4.3, A4.4, A5.1, A5.2, A5.4 (text in docs/v2/SCORECARD.md)
