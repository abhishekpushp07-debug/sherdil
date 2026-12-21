# Mission 11: Sarhad Paar

Part 2. Goal kind `survive`. Weather: none. Map 1500 x 1800 px.

- **Story:** Part 2 begins. You are across the border at night, in front of the first camp.
- **New here:** Drones. They fly over rocks, stop next to you and explode.
- **Feel:** A statement that Part 2 is harder: snipers at 0:40, drones at 1:00.
- **Owner's line (Hinglish):** Drone patthar ke upar se aata hai. Paas aake rukta hai aur laal ghera banata hai: us ghere se nikal jao ya pehle hi gira do.

## Stars
1. Win.  2. Kill 700 or more.  3. Lose at most 55 health.

## Coins
Win: 320 x (1 + 0.25 x stars this run), so 320, 400, 480, 560 for 0, 1, 2, 3 stars. Loss: 64. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 400}`

## Reference run (test player, seed 1999)
won true, 240 s, 1021 kills, level 18, health left 100, stars 3, fingerprint `7200:won:1021:690:35320:78057:18:1175173830`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.35 | 0.24 to 0.45 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 190 | 152 to 228 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.7 | 0.56 to 0.91 | Lower: more enemies and more josh from the start |
| goal seconds | objective.seconds | 240 | 192 to 288 | Length or strictness of the goal |
| star 2 | par.kills | 700 | set from playtests | About half of winning players should earn it |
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
