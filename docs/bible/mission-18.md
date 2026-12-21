# Mission 18: Safed Andhera

Part 2. Goal kind `survive`. Weather: night, blizzard. Map 1500 x 1800 px.

- **Story:** The last night before the mountain. Snow and darkness together.
- **New here:** Blizzard and night at once, sight 280 px.
- **Feel:** The biggest crowds in the game: the bot kills about 1,350.
- **Owner's line (Hinglish):** Raat aur toofan saath me. Barf par tez chalo. Toli jitni badi, utna aasaan.

## Stars
1. Win.  2. Kill 950 or more.  3. Lose at most 60 health.

## Coins
Win: 460 x (1 + 0.25 x stars this run), so 460, 575, 690, 805 for 0, 1, 2, 3 stars. Loss: 92. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 540}`

## Reference run (test player, seed 1999)
won true, 300 s, 1350 kills, level 21, health left 100, stars 3, fingerprint `9000:won:1350:2750:67545:124302:21:1196988024`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.49 | 0.34 to 0.64 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 200 | 160 to 240 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.65 | 0.52 to 0.85 | Lower: more enemies and more josh from the start |
| goal seconds | objective.seconds | 300 | 240 to 360 | Length or strictness of the goal |
| night vision | modifiers.night.vision | 280 | 224 to 336 | See the weather rule |
| night flareEvery | modifiers.night.flareEvery | 28 | 22.4 to 33.6 | See the weather rule |
| night flareFor | modifiers.night.flareFor | 7 | 5.6 to 8.4 | See the weather rule |
| blizzard playerSpeed | modifiers.blizzard.playerSpeed | 0.78 | 0.624 to 0.936 | See the weather rule |
| blizzard enemySpeed | modifiers.blizzard.enemySpeed | 0.72 | 0.576 to 0.864 | See the weather rule |
| blizzard vision | modifiers.blizzard.vision | 280 | 224 to 336 | See the weather rule |
| star 2 | par.kills | 950 | set from playtests | About half of winning players should earn it |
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
