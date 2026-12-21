# Mission 13: Chaar Adde

Part 2. Goal kind `destroy`. Weather: none. Map 1600 x 2400 px.

- **Story:** Four camps. The men who went to Phoolghati walked out of these.
- **New here:** Four bunkers as targets, two fixed guns that shell you, drones from 1:20.
- **Feel:** Mission 3 grown up. Flank under shellfire.
- **Owner's line (Hinglish):** Chaar adde, chaaron bunker. Do topein beech me khadi hain jo hilti nahi. Peeche se todo.

## Stars
1. Win.  2. Finish in 280 s or less.  3. Lose at most 55 health.

## Coins
Win: 360 x (1 + 0.25 x stars this run), so 360, 450, 540, 630 for 0, 1, 2, 3 stars. Loss: 72. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 440}`

## Reference run (test player, seed 1999)
won true, 219.9 s, 611 kills, level 15, health left 100, stars 3, fingerprint `6596:won:611:2950:109193:43334:15:3432513828`. Ten seeds: 9 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.39 | 0.27 to 0.51 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 170 | 136 to 204 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.9 | 0.72 to 1.17 | Lower: more enemies and more josh from the start |
| star 2 | par.seconds | 280 | set from playtests | About half of winning players should earn it |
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
