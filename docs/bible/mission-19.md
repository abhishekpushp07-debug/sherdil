# Mission 19: Kathin Chadhai

Part 2. Goal kind `climb`. Weather: shelling, rockfall. Map 900 x 14000 px.

- **Story:** The Sargana's camp is at the top of a 14,000 px climb.
- **New here:** A longer climb with boulders, light shelling, six bunkers and snipers.
- **Feel:** Mission 9 with everything added.
- **Owner's line (Hinglish):** Sabse lambi chadhai. Patthar aur gole dono. Dawai ke dabbe raste me hain, unhe mat chhodo.

## Stars
1. Win.  2. Finish in 480 s or less.  3. Lose at most 60 health.

## Coins
Win: 480 x (1 + 0.25 x stars this run), so 480, 600, 720, 840 for 0, 1, 2, 3 stars. Loss: 96. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 560}`

## Reference run (test player, seed 1999)
won true, 462.4 s, 777 kills, level 16, health left 100, stars 3, fingerprint `13871:won:777:5080:42539:25907:16:1543668412`. Ten seeds: 9 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.51 | 0.36 to 0.66 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 160 | 128 to 192 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 1.2 | 0.96 to 1.56 | Lower: more enemies and more josh from the start |
| goal speed | objective.speed | 0.6 | 0.48 to 0.72 | Length or strictness of the goal |
| shelling every | modifiers.shelling.every | 8 | 6.4 to 9.6 | See the weather rule |
| shelling count | modifiers.shelling.count | 1 | 0.8 to 1.2 | See the weather rule |
| shelling radius | modifiers.shelling.radius | 74 | 59.2 to 88.8 | See the weather rule |
| shelling damage | modifiers.shelling.damage | 20 | 16 to 24 | See the weather rule |
| shelling fuse | modifiers.shelling.fuse | 1.6 | 1.28 to 1.92 | See the weather rule |
| rockfall every | modifiers.rockfall.every | 1.9 | 1.52 to 2.28 | See the weather rule |
| rockfall damage | modifiers.rockfall.damage | 20 | 16 to 24 | See the weather rule |
| rockfall speed | modifiers.rockfall.speed | 215 | 172 to 258 | See the weather rule |
| star 2 | par.seconds | 480 | set from playtests | About half of winning players should earn it |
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
