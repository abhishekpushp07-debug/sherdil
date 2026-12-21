# Mission 15: Andheri Ghaati

Part 2. Goal kind `survive`. Weather: night, shelling. Map 1500 x 1800 px.

- **Story:** The valley road to the last camps runs between their guns.
- **New here:** Night and shelling at once. Drones from 1:40.
- **Feel:** You cannot see the enemy, only the warnings.
- **Owner's line (Hinglish):** Andhera bhi, gole bhi. Laal ghera andhere me saaf dikhta hai, wahi dekho.

## Stars
1. Win.  2. Kill 700 or more.  3. Lose at most 60 health.

## Coins
Win: 400 x (1 + 0.25 x stars this run), so 400, 500, 600, 700 for 0, 1, 2, 3 stars. Loss: 80. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 480}`

## Reference run (test player, seed 1999)
won true, 270 s, 1010 kills, level 19, health left 100, stars 3, fingerprint `8100:won:1010:2672:119450:58011:19:656067954`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.43 | 0.30 to 0.56 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 180 | 144 to 216 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.8 | 0.64 to 1.04 | Lower: more enemies and more josh from the start |
| goal seconds | objective.seconds | 270 | 216 to 324 | Length or strictness of the goal |
| night vision | modifiers.night.vision | 260 | 208 to 312 | See the weather rule |
| night flareEvery | modifiers.night.flareEvery | 30 | 24 to 36 | See the weather rule |
| night flareFor | modifiers.night.flareFor | 6 | 4.8 to 7.2 | See the weather rule |
| shelling every | modifiers.shelling.every | 4.5 | 3.6 to 5.4 | See the weather rule |
| shelling count | modifiers.shelling.count | 2 | 1.6 to 2.4 | See the weather rule |
| shelling radius | modifiers.shelling.radius | 76 | 60.8 to 91.2 | See the weather rule |
| shelling damage | modifiers.shelling.damage | 24 | 19.2 to 28.8 | See the weather rule |
| shelling fuse | modifiers.shelling.fuse | 1.6 | 1.28 to 1.92 | See the weather rule |
| star 2 | par.kills | 700 | set from playtests | About half of winning players should earn it |
| star 3 | par.hpLoss | 60 | set from playtests | About a third of winning players should earn it |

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
