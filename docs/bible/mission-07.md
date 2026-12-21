# Mission 7: Top Wala Morcha

Part 1. Goal kind `survive`. Weather: shelling. Map 1500 x 1800 px.

- **Story:** Their guns have found the range of our forward position.
- **New here:** Shelling: two red circles every 3.5 s. Top Wala crews from 1:40.
- **Feel:** Never still. The ground is the enemy.
- **Owner's line (Hinglish):** Zameen par laal ghera bane to dedh second me nikal jao. Baad me top wale khud aate hain, unhe maaro. Jeetne par Bofors Top.

## Stars
1. Win.  2. Kill 470 or more.  3. Lose at most 55 health.

## Coins
Win: 240 x (1 + 0.25 x stars this run), so 240, 300, 360, 420 for 0, 1, 2, 3 stars. Loss: 48. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "weapon", "id": "bofors"}`

## Reference run (test player, seed 1999)
won true, 240 s, 670 kills, level 15, health left 100, stars 3, fingerprint `7200:won:670:0:82018:71430:15:3578879619`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.27 | 0.19 to 0.35 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 160 | 128 to 192 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.9 | 0.72 to 1.17 | Lower: more enemies and more josh from the start |
| goal seconds | objective.seconds | 240 | 192 to 288 | Length or strictness of the goal |
| shelling every | modifiers.shelling.every | 3.5 | 2.8 to 4.2 | See the weather rule |
| shelling count | modifiers.shelling.count | 2 | 1.6 to 2.4 | See the weather rule |
| shelling radius | modifiers.shelling.radius | 78 | 62.4 to 93.6 | See the weather rule |
| shelling damage | modifiers.shelling.damage | 24 | 19.2 to 28.8 | See the weather rule |
| shelling fuse | modifiers.shelling.fuse | 1.5 | 1.2 to 1.8 | See the weather rule |
| star 2 | par.kills | 470 | set from playtests | About half of winning players should earn it |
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
