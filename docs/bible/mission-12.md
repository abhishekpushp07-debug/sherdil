# Mission 12: Raat Ki Rasad

Part 2. Goal kind `deliver`. Weather: night. Map 1000 x 6600 px.

- **Story:** The teams that will break the camps need explosives carried forward.
- **New here:** A delivery in the dark: four stops on a 6,600 px track.
- **Feel:** Mission 2 and mission 5 together.
- **Owner's line (Hinglish):** Raat me chaar thikane. Roshni Gola 1:00 par milta hai. Sniper upar se aate hain.

## Stars
1. Win.  2. Finish in 290 s or less.  3. Lose at most 55 health.

## Coins
Win: 340 x (1 + 0.25 x stars this run), so 340, 425, 510, 595 for 0, 1, 2, 3 stars. Loss: 68. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "coins", "amount": 420}`

## Reference run (test player, seed 1999)
won true, 205.4 s, 639 kills, level 14, health left 100, stars 2, fingerprint `6163:won:639:7722:51922:60394:14:562736263`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.37 | 0.26 to 0.48 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 160 | 128 to 192 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.8 | 0.64 to 1.04 | Lower: more enemies and more josh from the start |
| goal holdSeconds | objective.holdSeconds | 8 | 6.4 to 9.6 | Length or strictness of the goal |
| night vision | modifiers.night.vision | 260 | 208 to 312 | See the weather rule |
| night flareEvery | modifiers.night.flareEvery | 30 | 24 to 36 | See the weather rule |
| night flareFor | modifiers.night.flareFor | 6 | 4.8 to 7.2 | See the weather rule |
| star 2 | par.seconds | 290 | set from playtests | About half of winning players should earn it |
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
