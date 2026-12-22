# S005 Nishana aur apne-aap goli

## Why
The owner said shots that fire on their own are fine only if skill still matters. Where he stands, how he stands, whom he picks and when he holds fire must decide the fight.

## Stories
1. As a player, I want to shoot better when still and low so that positioning matters.
2. As a player, I want to stop all fire so that stealth is possible.
3. As a player, I want to tap an enemy to choose him so that I stay in command.

## Success
- Each term of the accuracy rule has a test.
- The soldier fires only above fire_at and never with goli roko on.
- A tapped target holds until dead or hidden 2 s.
- node tools/range2.ts all --check exits 0.
- Modes change rounds fired and bloom.

## Not in this phase
- No ammunition count or reload; phase 6 does that.
- No armour, head hits or damage falloff; phase 7 does that.
- Enemies do not shoot.

## Scorecard criteria this phase delivers
D10.1, D10.2, D10.3, D10.4, D7.1, D7.2, D7.3, E10.1, E8.1 (text in docs/v2/SCORECARD.md)
