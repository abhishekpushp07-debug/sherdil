# Mission 17: Top Ka Jawab

Part 2. Goal kind `destroy`. Weather: shelling. Map 1600 x 2400 px.

- **Story:** Three guns have been shelling our posts across the line since the operation began.
- **New here:** Three gun crews as targets, dug in and not moving, with two bunkers guarding them.
- **Feel:** A hunt under fire.
- **Owner's line (Hinglish):** Teen topein khamosh karni hain. Ye hilti nahi. Do bunker inki raksha karte hain, unke saamne mat aana.

## Stars
1. Win.  2. Finish in 240 s or less.  3. Lose at most 60 health.

## Coins
Win: 440 x (1 + 0.25 x stars this run), so 440, 550, 660, 770 for 0, 1, 2, 3 stars. Loss: 88. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 520}`

## Reference run (test player, seed 1999)
won true, 246.3 s, 733 kills, level 17, health left 100, stars 1, fingerprint `7390:won:733:11904:85137:82700:17:3484633222`. Ten seeds: 8 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.47 | 0.33 to 0.61 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 170 | 136 to 204 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.9 | 0.72 to 1.17 | Lower: more enemies and more josh from the start |
| shelling every | modifiers.shelling.every | 4 | 3.2 to 4.8 | See the weather rule |
| shelling count | modifiers.shelling.count | 2 | 1.6 to 2.4 | See the weather rule |
| shelling radius | modifiers.shelling.radius | 76 | 60.8 to 91.2 | See the weather rule |
| shelling damage | modifiers.shelling.damage | 24 | 19.2 to 28.8 | See the weather rule |
| shelling fuse | modifiers.shelling.fuse | 1.6 | 1.28 to 1.92 | See the weather rule |
| star 2 | par.seconds | 240 | set from playtests | About half of winning players should earn it |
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
