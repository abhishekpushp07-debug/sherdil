# Mission 14: Do Saathi

Part 2. Goal kind `rescue`. Weather: blizzard. Map 1200 x 3600 px.

- **Story:** A patrol was caught in the storm. Two men are down, far apart.
- **New here:** Two rescues, one after the other, in a light blizzard.
- **Feel:** The longest mission by the clock: about seven minutes for the bot.
- **Owner's line (Hinglish):** Do saathi, ek ek karke. Halka toofan hai. Pehle paas wale ko lao, phir door wale ko.

## Stars
1. Win.  2. Finish in 500 s or less.  3. Lose at most 60 health.

## Coins
Win: 380 x (1 + 0.25 x stars this run), so 380, 475, 570, 665 for 0, 1, 2, 3 stars. Loss: 76. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 460}`

## Reference run (test player, seed 1999)
won true, 297.4 s, 607 kills, level 14, health left 100, stars 3, fingerprint `8922:won:607:0:55887:342410:14:1010324642`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.41 | 0.29 to 0.53 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 170 | 136 to 204 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 1.1 | 0.88 to 1.43 | Lower: more enemies and more josh from the start |
| goal liftSeconds | objective.liftSeconds | 5 | 4 to 6 | Length or strictness of the goal |
| blizzard playerSpeed | modifiers.blizzard.playerSpeed | 0.92 | 0.736 to 1.104 | See the weather rule |
| blizzard enemySpeed | modifiers.blizzard.enemySpeed | 0.75 | 0.6 to 0.9 | See the weather rule |
| blizzard vision | modifiers.blizzard.vision | 360 | 288 to 432 | See the weather rule |
| star 2 | par.seconds | 500 | set from playtests | About half of winning players should earn it |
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
