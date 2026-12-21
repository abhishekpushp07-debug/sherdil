# Mission 2: Rasad Pahuchao

Part 1. Goal kind `deliver`. Weather: none. Map 1000 x 6000 px.

- **Story:** The men higher up have been without food and ammunition for a day. The track is long and they are waiting.
- **New here:** A tall map and the green rings. Tez Wala arrives at 0:30. An air-strike crate at 1:30.
- **Feel:** A journey. The player learns that standing in a ring under attack is a choice.
- **Owner's line (Hinglish):** Lamba raasta, teen thikane. Hare ghere me khade raho to bar bharta hai. Tez wale pehli baar yahan milte hain. Jeetne par Grenade.

## Stars
1. Win.  2. Finish in 300 s or less.  3. Lose at most 45 health.

## Coins
Win: 140 x (1 + 0.25 x stars this run), so 140, 175, 210, 245 for 0, 1, 2, 3 stars. Loss: 28. Kills: 1 coin per 10 kills. First-time star bonuses are separate.

## Reward for the first win
`{"kind": "weapon", "id": "grenade"}`

## Reference run (test player, seed 1999)
won true, 147.6 s, 448 kills, level 11, health left 100, stars 3, fingerprint `4428:won:448:0:54309:72246:11:1950959200`. Ten seeds: 10 wins.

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
| growth | `growth:` in this mission (add the line if absent; scale() gives the default) | 0.17 | 0.12 to 0.22 | Higher: later arrivals are tougher; harder at the end only |
| crowd | `maxAlive` | 140 | 112 to 168 | Caps the crowd; also the main cost on a slow phone |
| first wave | `waves[0]`: the fourth argument of the first `wv(...)` | 0.9 | 0.72 to 1.17 | Lower: more enemies and more josh from the start |
| goal holdSeconds | objective.holdSeconds | 8 | 6.4 to 9.6 | Length or strictness of the goal |
| star 2 | par.seconds | 300 | set from playtests | About half of winning players should earn it |
| star 3 | par.hpLoss | 45 | set from playtests | About a third of winning players should earn it |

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
