# Mission 20: Sargana Ka Adda

Part 2. Goal kind `boss`. Weather: none. Map 1500 x 2500 px.

- **Story:** The camp. Three bunkers, two guns, and the man who planned Phoolghati.
- **New here:** The second boss, with three bunkers in two lines.
- **Feel:** The hardest mission. The bot wins 3 times in 10.
- **Owner's line (Hinglish):** Aage wala bunker pehle, phir peeche ke do. Tab Sargana bahar aata hai. Operation Tilak yahin poora hota hai.

## Stars
1. Win.  2. Finish in 420 s or less.  3. Lose at most 65 health.

## Coins
Win: 500 x (1 + 0.25 x stars this run), so 500, 625, 750, 875 for 0, 1, 2, 3 stars. Loss: 100. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 1000}`

## Reference run (test player, seed 1999)
won true, 447.7 s, 2096 kills, level 25, health left 49, stars 1, fingerprint `13430:won:2096:38457:64454:129830:25:3745230192`. Ten seeds: 3 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.53 | 0.37 to 0.69 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 200 | 160 to 240 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.8 | 0.64 to 1.04 | Lower: more enemies and more josh from the start |
| star 2 | par.seconds | 420 | set from playtests | About half of winning players should earn it |
| star 3 | par.hpLoss | 65 | set from playtests | About a third of winning players should earn it |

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
