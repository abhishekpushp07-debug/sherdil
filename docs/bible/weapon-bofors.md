# Bofors Top (`bofors`)

Pattern: `barrage`. Range 760 px.

- **Feel:** A long wait, then the whole screen shakes. The owner's words: "poori screen par aag, lekin der se aati hai".
- **Role:** The panic button that presses itself. Clears the screen every 12 to 21 seconds.
- **Rule:** Every cooldown it drops `count` large shells. Even-numbered shells land on random enemies in view, odd-numbered on random points of the screen, each moved up to 50 px, 0.1 s apart, after a 1.6 s fuse.
- **Edge cases:** It will not fire at an empty screen. Screen shake is 9 px for Bofors blasts, 5 px for smaller ones.
- **Look:** Many large amber circles across the screen, 0.1 s apart, then a 9 px screen shake.
- **Sound:** whistle, then boom_big (names from `design/sfx.json`)
- **Tuning range:** Cooldown at level 1 from 18 to 24 s.

## Levels
| Level | Damage | Cooldown s | Count | Radius px | Damage a second on one enemy |
|---|---|---|---|---|---|
| 1 | 95 | 21.00 | 6 | 120 | 5 |
| 2 | 117 | 19.79 | 7 | 126 | 6 |
| 3 | 139 | 18.57 | 8 | 131 | 7 |
| 4 | 161 | 17.36 | 9 | 137 | 9 |
| 5 | 184 | 16.14 | 11 | 143 | 11 |
| 6 | 206 | 14.93 | 12 | 149 | 14 |
| 7 | 228 | 13.71 | 13 | 154 | 17 |
| 8 | 250 | 12.50 | 14 | 160 | 20 |

## Seconds to kill one enemy (base health, no growth)
| Level | Aam Sipahi | Tez Wala | Bhaari Wala |
|---|---|---|---|
| 1 | 2.7 | 1.5 | 15.5 |
| 2 | 2.0 | 1.2 | 11.8 |
| 3 | 1.6 | 0.9 | 9.4 |
| 4 | 1.3 | 0.8 | 7.5 |
| 5 | 1.1 | 0.6 | 6.1 |
| 6 | 0.9 | 0.5 | 5.1 |
| 7 | 0.7 | 0.4 | 4.2 |
| 8 | 0.6 | 0.3 | 3.5 |
