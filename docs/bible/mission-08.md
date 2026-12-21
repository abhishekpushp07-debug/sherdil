# Mission 8: Barf Ka Toofan

Part 1. Goal kind `survive`. Weather: blizzard. Map 1500 x 1800 px.

- **Story:** The weather closes in. Neither side can see, neither side can run.
- **New here:** Blizzard: everyone slow, sight 300 px. Many ice patches that make the soldier fast.
- **Feel:** Long and heavy. Five minutes, the biggest crowds of Part 1.
- **Owner's line (Hinglish):** Toofan me tum 75% speed par ho, dushman 70% par. Barf ke neele tukde par tum tez ho jaate ho. Jeetne par Lohe ki Jacket.

## Stars
1. Win.  2. Kill 850 or more.  3. Lose at most 55 health.

## Coins
Win: 260 x (1 + 0.25 x stars this run), so 260, 325, 390, 455 for 0, 1, 2, 3 stars. Loss: 52. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "passive", "id": "jacket"}`

## Reference run (test player, seed 1999)
won true, 300 s, 1222 kills, level 20, health left 100, stars 3, fingerprint `9000:won:1222:2442:44853:78637:20:2329446173`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.29 | 0.20 to 0.38 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 180 | 144 to 216 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.7 | 0.56 to 0.91 | Lower: more enemies and more josh from the start |
| goal seconds | objective.seconds | 300 | 240 to 360 | Length or strictness of the goal |
| blizzard playerSpeed | modifiers.blizzard.playerSpeed | 0.75 | 0.6 to 0.9 | See the weather rule |
| blizzard enemySpeed | modifiers.blizzard.enemySpeed | 0.7 | 0.56 to 0.84 | See the weather rule |
| blizzard vision | modifiers.blizzard.vision | 300 | 240 to 360 | See the weather rule |
| star 2 | par.kills | 850 | set from playtests | About half of winning players should earn it |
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
