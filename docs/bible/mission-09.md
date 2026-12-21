# Mission 9: Aakhri Chadhai

Part 1. Goal kind `climb`. Weather: rockfall. Map 900 x 12000 px.

- **Story:** The last slope below the peak. They roll rocks down it.
- **New here:** A 12,000 px climb at 60 percent speed. Boulders every 2 s. Five bunkers to pass, none to destroy.
- **Feel:** A run, not a fight. Rocks are cover from boulders and from bullets.
- **Owner's line (Hinglish):** Sirf upar pahuchna hai. Patthar ludhakta aaye to kisi bade patthar ke peeche ho jao, wo toot jayega. Jeetne par do aur Saathi.

## Stars
1. Win.  2. Finish in 360 s or less.  3. Lose at most 55 health.

## Coins
Win: 280 x (1 + 0.25 x stars this run), so 280, 350, 420, 490 for 0, 1, 2, 3 stars. Loss: 56. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "saathi", "kinds": ["gunner", "medic"]}`

## Reference run (test player, seed 1999)
won true, 343.4 s, 501 kills, level 14, health left 66, stars 3, fingerprint `10302:won:501:3360:36999:25885:14:2353089779`. Ten seeds: 9 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.31 | 0.22 to 0.40 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 150 | 120 to 180 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 1.4 | 1.12 to 1.82 | Lower: more enemies and more josh from the start |
| goal speed | objective.speed | 0.6 | 0.48 to 0.72 | Length or strictness of the goal |
| rockfall every | modifiers.rockfall.every | 2 | 1.6 to 2.4 | See the weather rule |
| rockfall damage | modifiers.rockfall.damage | 22 | 17.6 to 26.4 | See the weather rule |
| rockfall speed | modifiers.rockfall.speed | 200 | 160 to 240 | See the weather rule |
| star 2 | par.seconds | 360 | set from playtests | About half of winning players should earn it |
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
