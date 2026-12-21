# Drone (`drone`)

Health 9, speed 125 px/s, radius 9 px, touch damage 0, josh 2. Attack: `dive`.

- **Looks like:** A small dark X with four rotors and a shadow underneath.
- **Does:** Flies straight over rocks at 125 px/s. At 64 px it stops, marks a red circle on itself and explodes 0.8 s later.
- **Beat it with:** Shoot it on the way in (9 health), or step out of its circle.
- **Why it exists:** Part 2 only. The one enemy that ignores cover, so the player cannot simply hide behind a rock.
- **Appears in missions:** 11, 13, 15, 16, 17, 18, 20

## Health by mission and minute
An enemy that arrives in a wave has health = base x (1 + growth x minutes since the mission began), rounded. One placed on the map at the start has base x the mission's scale.hp instead. Columns are minutes 0 to 6 for arrivals.
| Mission | 0 min | 1 min | 2 min | 3 min | 4 min | 5 min | 6 min |
|---|---|---|---|---|---|---|---|
| 11 | 9 | 12 | 15 | 18 | 22 | 25 | 28 |
| 13 | 9 | 13 | 16 | 20 | 23 | 27 | 30 |
| 15 | 9 | 13 | 17 | 21 | 24 | 28 | 32 |
| 16 | 9 | 13 | 17 | 21 | 25 | 29 | 33 |
| 17 | 9 | 13 | 17 | 22 | 26 | 30 | 34 |
| 18 | 9 | 13 | 18 | 22 | 27 | 31 | 35 |
| 20 | 9 | 14 | 19 | 23 | 28 | 33 | 38 |
