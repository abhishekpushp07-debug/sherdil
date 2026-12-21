# Mission 6: Pul Par Kabza

Part 1. Goal kind `hold`. Weather: march. Map 460 x 1700 px.

- **Story:** One narrow bridge is the only way up for both sides. Tonight it is ours.
- **New here:** Holding a box. Enemies that march past instead of chasing. Josh that flies to you.
- **Feel:** A stand. The player learns to kill what matters first: the heavies.
- **Owner's line (Hinglish):** Hare dibbe se bahar 4 second se zyada nahi. Dushman tumhe chhod kar aage bhagta hai; 12 nikal gaye to haar. Jeetne par Bayonet Ghera.

## Stars
1. Win.  2. Kill 350 or more.  3. Lose at most 45 health.

## Coins
Win: 220 x (1 + 0.25 x stars this run), so 220, 275, 330, 385 for 0, 1, 2, 3 stars. Loss: 44. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "weapon", "id": "bayonet"}`

## Reference run (test player, seed 1999)
won false, 101.4 s, 129 kills, level 8, health left 100, stars 0, fingerprint `3041:lost:129:0:12787:91307:8:210308987`. Ten seeds: 8 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.25 | 0.17 to 0.33 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 150 | 120 to 180 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 1 | 0.80 to 1.30 | Lower: more enemies and more josh from the start |
| goal seconds | objective.seconds | 210 | 168 to 252 | Length or strictness of the goal |
| goal maxLeaks | objective.maxLeaks | 12 | 9.6 to 14.4 | Length or strictness of the goal |
| goal graceSeconds | objective.graceSeconds | 4 | 3.2 to 4.8 | Length or strictness of the goal |
| star 2 | par.kills | 350 | set from playtests | About half of winning players should earn it |
| star 3 | par.hpLoss | 45 | set from playtests | About a third of winning players should earn it |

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
