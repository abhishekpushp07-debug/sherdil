# Mission 16: Aakhri Pul

Part 2. Goal kind `hold`. Weather: march. Map 460 x 1700 px.

- **Story:** Their reinforcements have one bridge. Close it.
- **New here:** A longer hold with drones on the bridge. Fifteen may slip past.
- **Feel:** The hardest stand. The bot wins 6 times in 10.
- **Owner's line (Hinglish):** Saadhe chaar minute. Bhaari wale ko pehle roko. Drone pul par aaye to gira do.

## Stars
1. Win.  2. Kill 390 or more.  3. Lose at most 55 health.

## Coins
Win: 420 x (1 + 0.25 x stars this run), so 420, 525, 630, 735 for 0, 1, 2, 3 stars. Loss: 84. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 500}`

## Reference run (test player, seed 1999)
won true, 270 s, 563 kills, level 16, health left 100, stars 3, fingerprint `8100:won:563:0:16423:91800:16:40299590`. Ten seeds: 6 wins.

## Playtest form (ask the owner these six, in these words)
1. Kitni baar me pehli jeet mili?
2. Sabse zyada kis cheez se mare?
3. Kaun sa pal sabse mazedaar tha?
4. Kya samajh nahi aaya?
5. Bahut aasaan / theek / bahut mushkil?
6. Kitne taare mile?

Also ask, in these words: "Teeno baar result screen par jo kills, time aur bachi health dikhi, wo bhi likh do." The star targets are set from these numbers; without them the targets stay as they are.

## Tuning knobs
Only these fields of this mission may be tuned, and only inside the safe range. "Path" is the path inside the mission record in `src/core/data/missions.ts`.
| Knob | Path | Now | Safe range | What it changes |
|---|---|---|---|---|
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.45 | 0.32 to 0.59 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 170 | 136 to 204 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.85 | 0.68 to 1.10 | Lower: more enemies and more josh from the start |
| goal seconds | objective.seconds | 270 | 216 to 324 | Length or strictness of the goal |
| goal maxLeaks | objective.maxLeaks | 15 | 12 to 18 | Length or strictness of the goal |
| goal graceSeconds | objective.graceSeconds | 4 | 3.2 to 4.8 | Length or strictness of the goal |
| star 2 | par.kills | 390 | set from playtests | About half of winning players should earn it |
| star 3 | par.hpLoss | 55 | set from playtests | About a third of winning players should earn it |

## If he says...
| He says | Turn |
|---|---|
| "bahut mushkil" and dies in the first 2 minutes | first wave: raise by 10 to 20 percent |
| "bahut mushkil" and dies late | growth: lower by 10 to 20 percent |
| "bahut aasaan" | growth: raise by 10 to 20 percent |
| "phone atakta hai" | crowd: lower by 10 to 20 percent |
| "bahut lamba" or "bahut chhota" | the goal knob: 10 to 20 percent |
| "taare nahi milte" or "taare bahut aasaan" | star 2 or star 3 only |
| anything about a weapon or an enemy | not a mission knob: write it in findings, change nothing |
