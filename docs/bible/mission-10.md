# Mission 10: Sher Choti

Part 1. Goal kind `boss`. Weather: none. Map 1500 x 2000 px.

- **Story:** Sher Choti. Two bunkers, and behind them the man who led the intruders up.
- **New here:** The first boss, who cannot be hurt while a bunker stands. Four power crates.
- **Feel:** The longest mission of Part 1: about five and a half minutes for the bot. It ends with the Tiranga on the peak.
- **Owner's line (Hinglish):** Pehle dono bunker peeche se todo. Tab Commander bahar aata hai. Usse 300 px door raho, patthar uski goli rokte hain. Jeetne par Endless Mode.

## Stars
1. Win.  2. Finish in 360 s or less.  3. Lose at most 60 health.

## Coins
Win: 300 x (1 + 0.25 x stars this run), so 300, 375, 450, 525 for 0, 1, 2, 3 stars. Loss: 60. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "mode", "id": "endless"}`

## Reference run (test player, seed 1999)
won true, 273.4 s, 978 kills, level 18, health left 63, stars 2, fingerprint `8202:won:978:15135:88395:183944:18:4247682083`. Ten seeds: 6 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.33 | 0.23 to 0.43 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 180 | 144 to 216 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.9 | 0.72 to 1.17 | Lower: more enemies and more josh from the start |
| star 2 | par.seconds | 360 | set from playtests | About half of winning players should earn it |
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
