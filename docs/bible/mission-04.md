# Mission 4: Saathi Ko Bachao

Part 1. Goal kind `rescue`. Weather: none. Map 1200 x 4000 px.

- **Story:** One of ours went up alone last night and did not come back. He is alive, in the open, 3,400 px up the slope.
- **New here:** Lifting and carrying. Slow feet and half fire rate on the way home. Tiranga Josh at 2:30 for the walk back.
- **Feel:** The owner called this the hardest. The way up is quick; the way down is long and every runner can catch you.
- **Owner's line (Hinglish):** Saathi tak jao, 5 second paas raho, wo kandhe par aa jayega. Wapasi me tum dheeme ho aur goli bhi dheere chalti hai. Jeetne par pehla Saathi Fauji.

## Stars
1. Win.  2. Finish in 300 s or less.  3. Lose at most 50 health.

## Coins
Win: 180 x (1 + 0.25 x stars this run), so 180, 225, 270, 315 for 0, 1, 2, 3 stars. Loss: 36. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "saathi", "kinds": ["rifle"]}`

## Reference run (test player, seed 1999)
won true, 277.3 s, 606 kills, level 14, health left 100, stars 3, fingerprint `8318:won:606:0:64597:383356:14:1841560203`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.21 | 0.15 to 0.27 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 150 | 120 to 180 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 1.1 | 0.88 to 1.43 | Lower: more enemies and more josh from the start |
| goal liftSeconds | objective.liftSeconds | 5 | 4 to 6 | Length or strictness of the goal |
| star 2 | par.seconds | 300 | set from playtests | About half of winning players should earn it |
| star 3 | par.hpLoss | 50 | set from playtests | About a third of winning players should earn it |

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
