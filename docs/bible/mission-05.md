# Mission 5: Raat Ka Hamla

Part 1. Goal kind `survive`. Weather: night. Map 1500 x 1800 px.

- **Story:** They come back in the dark to take the post again.
- **New here:** Night. Snipers and their red line. Roshni Gola crates at 1:10 and 2:50, and an automatic flare every 32 s.
- **Feel:** Tense and close. The player should feel relief every time a flare goes up.
- **Owner's line (Hinglish):** Andhere me sirf 250 px dikhta hai. Sniper ki laal line andhere me bhi dikhti hai, us par mat ruko. Jeetne par Sniper Saathi.

## Stars
1. Win.  2. Kill 520 or more.  3. Lose at most 50 health.

## Coins
Win: 200 x (1 + 0.25 x stars this run), so 200, 250, 300, 350 for 0, 1, 2, 3 stars. Loss: 40. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "saathi", "kinds": ["marksman"]}`

## Reference run (test player, seed 1999)
won true, 240 s, 743 kills, level 16, health left 100, stars 3, fingerprint `7200:won:743:0:52799:117838:16:3466149825`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.23 | 0.16 to 0.30 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 160 | 128 to 192 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.9 | 0.72 to 1.17 | Lower: more enemies and more josh from the start |
| goal seconds | objective.seconds | 240 | 192 to 288 | Length or strictness of the goal |
| night vision | modifiers.night.vision | 250 | 200 to 300 | See the weather rule |
| night flareEvery | modifiers.night.flareEvery | 32 | 25.6 to 38.4 | See the weather rule |
| night flareFor | modifiers.night.flareFor | 6 | 4.8 to 7.2 | See the weather rule |
| star 2 | par.kills | 520 | set from playtests | About half of winning players should earn it |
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
