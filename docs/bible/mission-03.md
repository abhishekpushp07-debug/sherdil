# Mission 3: Bunker Todo

Part 1. Goal kind `destroy`. Weather: none. Map 1500 x 2300 px.

- **Story:** Three machine-gun nests cover the slope. Nobody goes up until they are gone.
- **New here:** Bunkers and the rule that makes them: armoured from the front, soft from behind. Bhaari Wala at 1:30.
- **Feel:** A puzzle with shooting. The red fan on the map plan shows exactly where not to stand.
- **Owner's line (Hinglish):** Teen bunker. Saamne se goli ka asar das me se ek hissa. Ghum ke peeche jao to poora asar. Jeetne par Mortar.

## Stars
1. Win.  2. Finish in 180 s or less.  3. Lose at most 50 health.

## Coins
Win: 160 x (1 + 0.25 x stars this run), so 160, 200, 240, 280 for 0, 1, 2, 3 stars. Loss: 32. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "weapon", "id": "mortar"}`

## Reference run (test player, seed 1999)
won true, 180.2 s, 374 kills, level 11, health left 100, stars 2, fingerprint `5407:won:374:0:74563:30039:11:29392493`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.19 | 0.13 to 0.25 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 140 | 112 to 168 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 1.1 | 0.88 to 1.43 | Lower: more enemies and more josh from the start |
| star 2 | par.seconds | 180 | set from playtests | About half of winning players should earn it |
| star 3 | par.hpLoss | 50 | set from playtests | About a third of winning players should earn it |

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
