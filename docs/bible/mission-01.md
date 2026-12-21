# Mission 1: Chowki Bachao

Part 1. Goal kind `survive`. Weather: none. Map 1400 x 1800 px.

- **Story:** Night has passed since the order. The lower post is the first thing the intruders want back, and you are the only one in it.
- **New here:** Movement, auto-fire, josh, the first cards. One Gussa crate at 1:50 so the first run ends on a high.
- **Feel:** Easy. A new player should win on the first or second try and reach about level 10.
- **Owner's line (Hinglish):** Pehla mission seekhne ke liye hai: chalo, josh uthao, card chuno. Sirf aam sipahi aate hain. 3 minute tike to LMG khulti hai.

## Stars
1. Win.  2. Kill 280 or more.  3. Lose at most 40 health.

## Coins
Win: 120 x (1 + 0.25 x stars this run), so 120, 150, 180, 210 for 0, 1, 2, 3 stars. Loss: 24. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "weapon", "id": "lmg"}`

## Reference run (test player, seed 1999)
won true, 180 s, 397 kills, level 12, health left 100, stars 3, fingerprint `5400:won:397:0:28400:97988:12:2989170952`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.15 | 0.10 to 0.20 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 120 | 96 to 144 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 1 | 0.80 to 1.30 | Lower: more enemies and more josh from the start |
| goal seconds | objective.seconds | 180 | 144 to 216 | Length or strictness of the goal |
| star 2 | par.kills | 280 | set from playtests | About half of winning players should earn it |
| star 3 | par.hpLoss | 40 | set from playtests | About a third of winning players should earn it |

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
