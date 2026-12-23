# N027 · Three simple players on the whole enemy

Measured for N045 on `withDirector()`, on the commit that adds this file. Nothing in the game was changed. Command: `native/rules/gradlew -p native/ai :n027:test --tests '*PlayersRun'`, about 20 s.

One map, 15 pieces of cover, eight men on patrol scaled by level, starting 25 to 50 m away. INSAS and pistol, never healed, limit 180 s, ten seeds a row. A gap of one or two wins means little. A win means nobody is left fighting.

- **DUCKS** takes cover 0.23 s after every warning, also one from a man he cannot see, and fights in between.
- **STANDS** never moves or ducks.
- **STAYS** goes to one piece of cover and never leaves it.
- The variants of DUCKS were written after the first results were seen.
- **Flanked:** an alert man within his own sight range, with a clear line both ways, more than 60 degrees off the front of the cover in use.


## CLEAR, armour of level 2

| player | level | men | won | died | time out | health lost | rounds at him | bullet hits | blast hits | runs flanked | flanks a run | flank hits | kills | first flank at | seconds |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| DUCKS | RANGROOT | 7 | 6 | 3 | 1 | 54.2 | 84.6 | 7.2 | 0.0 | 6 | 1.5 | 2.2 | 5.1 | 19.3 | 98.1 |
| DUCKS | JAWAN | 8 | 1 | 9 | 0 | 90.0 | 64.8 | 9.3 | 0.0 | 6 | 1.3 | 3.0 | 3.0 | 15.1 | 41.2 |
| DUCKS | COMMANDO | 9 | 2 | 6 | 2 | 68.6 | 90.7 | 5.3 | 0.0 | 8 | 0.9 | 0.6 | 4.3 | 38.6 | 73.1 |
| DUCKS | SHERDIL | 10 | 0 | 8 | 2 | 80.0 | 91.3 | 4.8 | 0.0 | 8 | 1.0 | 1.6 | 2.6 | 16.1 | 52.7 |
| STANDS | RANGROOT | 7 | 7 | 3 | 0 | 72.1 | 40.8 | 10.1 | 0.0 | 3 | 0.3 | 0.0 | 6.3 | 10.8 | 24.5 |
| STANDS | JAWAN | 8 | 3 | 7 | 0 | 83.3 | 33.0 | 9.2 | 0.0 | 2 | 0.2 | 0.0 | 4.8 | 12.3 | 15.8 |
| STANDS | COMMANDO | 9 | 0 | 10 | 0 | 100.0 | 19.1 | 7.8 | 0.0 | 1 | 0.1 | 0.0 | 3.1 | 11.3 | 9.9 |
| STANDS | SHERDIL | 10 | 0 | 10 | 0 | 100.0 | 12.5 | 5.9 | 0.0 | 0 | 0.0 | 0.0 | 2.2 | never | 6.9 |
| STAYS | RANGROOT | 7 | 6 | 4 | 0 | 64.3 | 86.9 | 9.9 | 0.0 | 1 | 0.1 | 0.5 | 5.6 | 14.0 | 36.2 |
| STAYS | JAWAN | 8 | 1 | 9 | 0 | 93.1 | 90.7 | 9.0 | 0.0 | 3 | 1.0 | 0.3 | 3.4 | 13.8 | 31.3 |
| STAYS | COMMANDO | 9 | 0 | 10 | 0 | 100.0 | 63.3 | 8.5 | 0.0 | 2 | 0.2 | 0.0 | 2.5 | 16.9 | 21.2 |
| STAYS | SHERDIL | 10 | 0 | 10 | 0 | 100.0 | 41.8 | 6.1 | 0.0 | 3 | 0.4 | 0.0 | 2.0 | 14.1 | 16.3 |
| DUCKS_WEIGHS | RANGROOT | 7 | 7 | 2 | 1 | 38.5 | 90.8 | 5.2 | 0.0 | 6 | 1.0 | 0.0 | 5.6 | 19.3 | 112.1 |
| DUCKS_WEIGHS | JAWAN | 8 | 1 | 9 | 0 | 90.0 | 82.8 | 9.6 | 0.0 | 6 | 0.9 | 0.3 | 3.2 | 15.1 | 54.6 |
| DUCKS_WEIGHS | COMMANDO | 9 | 2 | 6 | 2 | 69.9 | 92.1 | 5.4 | 0.0 | 8 | 0.8 | 0.4 | 4.3 | 38.6 | 71.9 |
| DUCKS_WEIGHS | SHERDIL | 10 | 0 | 8 | 2 | 80.0 | 104.4 | 4.8 | 0.0 | 8 | 1.0 | 0.4 | 2.6 | 16.1 | 57.4 |
| DUCKS_STAYS | RANGROOT | 7 | 8 | 1 | 1 | 40.5 | 67.5 | 0.2 | 1.5 | 3 | 0.3 | 0.2 | 6.5 | 13.9 | 106.9 |
| DUCKS_STAYS | JAWAN | 8 | 4 | 6 | 0 | 80.3 | 94.8 | 0.0 | 2.3 | 4 | 1.0 | 0.0 | 5.3 | 14.4 | 82.4 |
| DUCKS_STAYS | COMMANDO | 9 | 3 | 5 | 2 | 55.2 | 109.5 | 0.0 | 1.1 | 1 | 0.2 | 0.0 | 4.7 | 39.2 | 97.6 |
| DUCKS_STAYS | SHERDIL | 10 | 1 | 6 | 3 | 73.3 | 130.5 | 0.3 | 1.3 | 4 | 0.7 | 0.3 | 4.2 | 16.9 | 85.6 |

## NIGHT, no armour

| player | level | men | won | died | time out | health lost | rounds at him | bullet hits | blast hits | runs flanked | flanks a run | flank hits | kills | first flank at | seconds |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| DUCKS | RANGROOT | 7 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 7.0 | never | 15.7 |
| DUCKS | JAWAN | 8 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 8.0 | never | 17.3 |
| DUCKS | COMMANDO | 9 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 9.0 | never | 18.8 |
| DUCKS | SHERDIL | 10 | 8 | 2 | 0 | 20.0 | 4.3 | 0.8 | 0.0 | 2 | 0.3 | 0.1 | 9.6 | 36.3 | 27.4 |
| STANDS | RANGROOT | 7 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 7.0 | never | 13.7 |
| STANDS | JAWAN | 8 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 8.0 | never | 14.8 |
| STANDS | COMMANDO | 9 | 9 | 1 | 0 | 10.0 | 0.6 | 0.5 | 0.0 | 0 | 0.0 | 0.0 | 8.7 | never | 15.7 |
| STANDS | SHERDIL | 10 | 4 | 6 | 0 | 78.2 | 5.8 | 3.0 | 0.0 | 0 | 0.0 | 0.0 | 9.2 | never | 21.7 |
| STAYS | RANGROOT | 7 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 7.0 | never | 16.1 |
| STAYS | JAWAN | 8 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 8.0 | never | 18.2 |
| STAYS | COMMANDO | 9 | 10 | 0 | 0 | 0.0 | 0.4 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 9.0 | never | 19.7 |
| STAYS | SHERDIL | 10 | 10 | 0 | 0 | 18.6 | 5.2 | 0.6 | 0.0 | 1 | 0.1 | 0.0 | 10.0 | 21.7 | 25.5 |
| DUCKS_WEIGHS | RANGROOT | 7 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 7.0 | never | 15.7 |
| DUCKS_WEIGHS | JAWAN | 8 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 8.0 | never | 17.3 |
| DUCKS_WEIGHS | COMMANDO | 9 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 9.0 | never | 18.8 |
| DUCKS_WEIGHS | SHERDIL | 10 | 8 | 2 | 0 | 20.0 | 4.3 | 0.8 | 0.0 | 2 | 0.3 | 0.1 | 9.6 | 36.3 | 27.4 |
| DUCKS_STAYS | RANGROOT | 7 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 7.0 | never | 15.7 |
| DUCKS_STAYS | JAWAN | 8 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 8.0 | never | 17.3 |
| DUCKS_STAYS | COMMANDO | 9 | 10 | 0 | 0 | 0.0 | 0.0 | 0.0 | 0.0 | 0 | 0.0 | 0.0 | 9.0 | never | 18.8 |
| DUCKS_STAYS | SHERDIL | 10 | 8 | 2 | 0 | 20.0 | 2.7 | 0.0 | 0.2 | 0 | 0.0 | 0.0 | 9.6 | never | 25.2 |

## CLEAR, no armour

| player | level | men | won | died | time out | health lost | rounds at him | bullet hits | blast hits | runs flanked | flanks a run | flank hits | kills | first flank at | seconds |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| DUCKS | RANGROOT | 7 | 4 | 6 | 0 | 60.0 | 63.6 | 5.0 | 0.0 | 6 | 1.2 | 1.6 | 4.4 | 19.3 | 64.8 |
| DUCKS | JAWAN | 8 | 1 | 9 | 0 | 90.0 | 51.2 | 5.9 | 0.0 | 6 | 1.1 | 1.8 | 3.0 | 15.1 | 38.4 |
| DUCKS | COMMANDO | 9 | 2 | 6 | 2 | 74.3 | 86.8 | 3.6 | 0.0 | 8 | 0.9 | 0.6 | 4.3 | 38.6 | 72.8 |
| DUCKS | SHERDIL | 10 | 0 | 8 | 2 | 80.0 | 87.9 | 3.1 | 0.0 | 8 | 1.0 | 1.0 | 2.6 | 16.1 | 52.3 |
| STANDS | RANGROOT | 7 | 4 | 6 | 0 | 86.3 | 28.6 | 7.8 | 0.0 | 4 | 0.4 | 0.0 | 5.4 | 11.0 | 19.1 |
| STANDS | JAWAN | 8 | 2 | 8 | 0 | 90.4 | 19.1 | 5.9 | 0.0 | 3 | 0.3 | 0.0 | 4.3 | 11.1 | 12.5 |
| STANDS | COMMANDO | 9 | 0 | 10 | 0 | 100.0 | 12.5 | 5.0 | 0.0 | 0 | 0.0 | 0.0 | 2.7 | never | 8.3 |
| STANDS | SHERDIL | 10 | 0 | 10 | 0 | 100.0 | 7.3 | 3.9 | 0.0 | 0 | 0.0 | 0.0 | 2.1 | never | 5.8 |
| STAYS | RANGROOT | 7 | 5 | 5 | 0 | 74.6 | 62.3 | 7.2 | 0.0 | 1 | 0.1 | 0.1 | 5.0 | 14.0 | 29.0 |
| STAYS | JAWAN | 8 | 1 | 9 | 0 | 95.2 | 67.9 | 5.5 | 0.0 | 3 | 0.6 | 0.1 | 3.2 | 13.8 | 25.0 |
| STAYS | COMMANDO | 9 | 0 | 10 | 0 | 100.0 | 44.6 | 5.3 | 0.0 | 0 | 0.0 | 0.0 | 2.4 | never | 16.7 |
| STAYS | SHERDIL | 10 | 0 | 10 | 0 | 100.0 | 27.9 | 4.2 | 0.0 | 1 | 0.2 | 0.0 | 2.0 | 12.0 | 13.4 |
| DUCKS_WEIGHS | RANGROOT | 7 | 6 | 4 | 0 | 44.6 | 72.8 | 3.7 | 0.0 | 6 | 0.9 | 0.0 | 5.2 | 19.3 | 86.2 |
| DUCKS_WEIGHS | JAWAN | 8 | 1 | 9 | 0 | 90.0 | 51.7 | 6.0 | 0.0 | 6 | 0.7 | 0.1 | 3.0 | 15.1 | 41.5 |
| DUCKS_WEIGHS | COMMANDO | 9 | 2 | 6 | 2 | 76.5 | 88.2 | 3.7 | 0.0 | 8 | 0.8 | 0.4 | 4.3 | 38.6 | 71.6 |
| DUCKS_WEIGHS | SHERDIL | 10 | 0 | 8 | 2 | 80.0 | 88.1 | 3.1 | 0.0 | 8 | 0.9 | 0.2 | 2.6 | 16.1 | 51.6 |
| DUCKS_STAYS | RANGROOT | 7 | 8 | 2 | 0 | 47.4 | 56.9 | 0.2 | 1.1 | 3 | 0.3 | 0.2 | 6.1 | 13.9 | 87.1 |
| DUCKS_STAYS | JAWAN | 8 | 2 | 8 | 0 | 86.9 | 66.0 | 0.0 | 1.7 | 4 | 0.9 | 0.0 | 4.1 | 14.4 | 60.5 |
| DUCKS_STAYS | COMMANDO | 9 | 3 | 5 | 2 | 58.7 | 104.0 | 0.0 | 1.0 | 1 | 0.2 | 0.0 | 4.7 | 39.2 | 96.8 |
| DUCKS_STAYS | SHERDIL | 10 | 0 | 8 | 2 | 80.0 | 90.4 | 0.0 | 0.8 | 3 | 0.4 | 0.0 | 2.6 | 14.5 | 53.3 |

# Can anybody win Sherdil by day?

**Yes.** A strong player without armour, 40 seeds at acb86ed8, won / died / timed out:

| player | Commando | Sherdil |
|---|---|---|
| v2, starts at the rear berm, never hunts | 15 / 1 / 24 | 11 / 1 / 28 |
| v10, sandbags, hunts the last men | 11 / 26 / 3 | 8 / 28 / 4 |
| v11, berm, hunts the last men | 15 / 25 / 0 | 9 / 30 / 1 |

He answers every warning in 0.23 s, and the versions were chosen after seeing seeds 1 to 10. On the 30 other seeds he won Sherdil 7, 6 and 5 times. He never heals, because no such rule was found.

**He is no upper bound, as this file first said.** The reviewer changed one line, so that he no longer ducks at warnings of men he cannot see. That doubles his wins on Sherdil. 40 seeds, won / died / timed out, with newer rules:

| player | Commando | Sherdil |
|---|---|---|
| v2 | 24 / 0 / 16 | 10 / 1 / 29 |
| v10 | 19 / 21 / 0 | 11 / 28 / 1 |
| **v13, v2 that fears only men he sees** | **37 / 3 / 0** | **23 / 17 / 0** |
| **v14, v10 that fears only men he sees** | **33 / 7 / 0** | **23 / 17 / 0** |

He reads which men are visible in every direction. Hardly any of those sightings (0 to 7 of about 47000) were off the screen.

**The berm is a safe place.** It lies beyond the riflemen's 45 m sight, while the INSAS picks targets up to 80 m. He lost almost no health there. A real map should not start him beside such a place.

Again with newer rules, 10 seeds (`--tests '*StrongRun'`):

| no armour, 10 seeds | level | won | died | time out | health lost | he fires | he hits | left | bullet hits | blasts | kills | nearest man | seconds |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| v2 berm | RANGROOT | 10 | 0 | 0 | 0.0 | 49.8 | 33.1 | 60.2 | 0.0 | 0.0 | 7.0 | 45.2 | 20.1 |
| v2 berm | JAWAN | 8 | 0 | 2 | 0.0 | 54.0 | 36.0 | 56.0 | 0.0 | 0.0 | 7.8 | 45.0 | 52.6 |
| v2 berm | COMMANDO | 7 | 0 | 3 | 0.0 | 58.5 | 40.6 | 51.5 | 0.0 | 0.0 | 8.6 | 44.2 | 74.1 |
| v2 berm | SHERDIL | 2 | 0 | 8 | 1.8 | 63.6 | 42.2 | 46.4 | 0.1 | 0.0 | 9.2 | 40.8 | 148.2 |
| v10 v1, then hunts | RANGROOT | 4 | 5 | 1 | 64.3 | 57.0 | 34.3 | 53.0 | 6.2 | 0.0 | 6.0 | 30.7 | 91.1 |
| v10 v1, then hunts | JAWAN | 5 | 5 | 0 | 56.5 | 54.5 | 36.2 | 55.5 | 3.4 | 0.0 | 7.4 | 41.9 | 38.7 |
| v10 v1, then hunts | COMMANDO | 7 | 3 | 0 | 32.2 | 62.7 | 41.3 | 47.3 | 1.9 | 0.0 | 8.4 | 41.9 | 45.1 |
| v10 v1, then hunts | SHERDIL | 2 | 8 | 0 | 80.0 | 63.0 | 41.6 | 47.0 | 3.4 | 0.0 | 8.6 | 40.0 | 51.6 |
| v11 v2, hunts any number | RANGROOT | 10 | 0 | 0 | 0.0 | 49.8 | 33.1 | 60.2 | 0.0 | 0.0 | 7.0 | 45.2 | 20.1 |
| v11 v2, hunts any number | JAWAN | 8 | 2 | 0 | 20.0 | 54.0 | 36.0 | 56.0 | 1.7 | 0.0 | 7.8 | 44.2 | 25.5 |
| v11 v2, hunts any number | COMMANDO | 6 | 4 | 0 | 40.0 | 57.8 | 40.0 | 52.2 | 2.1 | 0.0 | 8.4 | 43.3 | 29.6 |
| v11 v2, hunts any number | SHERDIL | 3 | 7 | 0 | 79.4 | 62.8 | 41.6 | 47.2 | 3.6 | 0.0 | 9.0 | 40.5 | 52.5 |

**The wins from the berm do not show that Sherdil is fair.** With the rules of bacb0f98, 40 seeds, v13 won 21 of 40 there and lost no health at all in 80 fights: the men see 45 m and he fires to 80 m. The players who start at the sandbags, v10 and v14, won 15 of 40 each, died 6 times and timed out 19 times. They are the better measure.

**With a person's reaction.** Until ee1d02ba he answered every warning after 7 ticks, 0.23 s. Now he takes 0.35 to 0.7 s, anew each time. The same rules, 0198a683, no armour, seeds 1 to 10, `--tests '*StrongRun'`, won of 10 and health lost:

| Player | Rangroot | Jawan | Commando | Sherdil |
|---|---|---|---|---|
| v10, 7 ticks | 7, 56.7 | 3, 84.1 | 1, 91.8 | 3, 84.3 |
| v10, like a person | 5, 73.6 | 2, 80.0 | 0, 100.0 | 2, 86.8 |
| v14, 7 ticks | 9, 66.4 | 1, 91.6 | 0, 100.0 | 2, 86.8 |
| v14, like a person | 5, 69.7 | 3, 75.3 | 0, 100.0 | 2, 86.8 |

v2 and v13 at the berm win all 10 on every level without losing health, before and after. At the sandbags v10 falls from 14 to 9 wins of 40 and v14 from 12 to 10. Ten seeds a level are too few to call that a real loss. Every older row above has the reaction of 7 ticks.

# What is cover worth?

At acb86ed8, 60 seeds, level 2 armour, the player in the open won 45, 7, 0, 0 and the one who stays in cover 44, 5, 0, 0. So the open was not really better; ten seeds were too few. Cover gained him nothing because this simple player ducks 1.5 s after every hit: he fired 1.60 rounds a second against 2.93, and lived twice as long under half the hit chance. Without that duck he won 53, 21 and 1 on Rangroot, Jawan and Sherdil. No rule change is suggested.

Again with newer rules, 20 seeds (`--tests '*CoverRun'`):

| player | level | won of 20 | seconds | ducked % | he fires a second | rounds at him | hits on him |
|---|---|---|---|---|---|---|---|
| in the open | RANGROOT | 15 | 47.9 | 0 | 1.34 | 26.8 | 7.2 |
| in the open | JAWAN | 4 | 30.9 | 0 | 1.90 | 36.8 | 10.0 |
| in the open | COMMANDO | 2 | 12.3 | 0 | 3.08 | 19.8 | 7.4 |
| in the open | SHERDIL | 0 | 8.2 | 0 | 3.15 | 17.1 | 6.2 |
| sandbags, ducks 1.5 s after a hit | RANGROOT | 10 | 91.7 | 18 | 0.82 | 53.6 | 6.3 |
| sandbags, ducks 1.5 s after a hit | JAWAN | 6 | 50.3 | 30 | 1.17 | 53.4 | 8.0 |
| sandbags, ducks 1.5 s after a hit | COMMANDO | 2 | 24.3 | 48 | 1.73 | 50.1 | 7.5 |
| sandbags, ducks 1.5 s after a hit | SHERDIL | 0 | 17.1 | 47 | 1.72 | 37.3 | 6.0 |
| sandbags, ducks only to reload | RANGROOT | 14 | 83.3 | 10 | 0.89 | 35.5 | 3.3 |
| sandbags, ducks only to reload | JAWAN | 7 | 72.2 | 12 | 1.03 | 55.6 | 7.5 |
| sandbags, ducks only to reload | COMMANDO | 3 | 31.5 | 21 | 1.85 | 55.9 | 7.7 |
| sandbags, ducks only to reload | SHERDIL | 0 | 14.3 | 26 | 2.53 | 40.5 | 6.7 |
| sandbags, ducks at each warning | RANGROOT | 8 | 129.8 | 63 | 0.52 | 61.9 | 2.5 |
| sandbags, ducks at each warning | JAWAN | 5 | 112.6 | 71 | 0.54 | 85.7 | 4.5 |
| sandbags, ducks at each warning | COMMANDO | 0 | 88.9 | 76 | 0.59 | 107.5 | 3.3 |
| sandbags, ducks at each warning | SHERDIL | 0 | 45.7 | 75 | 0.71 | 105.7 | 4.4 |

## After the repairs in N024

Before them, badly hurt men could heal again and again, and fights in cover dragged on to the time limit. Since de2945e28 each man falls back to heal once. 20 seeds, with sherdil-next 50f46b419 joined. On Rangroot and Jawan cover is now worth more than the open:

| player | level | won of 20 | died | timed out | health lost | men patched up | seconds | ducked % | he fires a second | rounds at him | hits on him |
|---|---|---|---|---|---|---|---|---|---|---|---|
| in the open | RANGROOT | 13 | 7 | 0 | 80 | 1.5 | 57.9 | 0 | 1.08 | 41.5 | 11.2 |
| in the open | JAWAN | 0 | 20 | 0 | 100 | 0.4 | 16.0 | 0 | 2.52 | 39.5 | 11.7 |
| in the open | COMMANDO | 1 | 19 | 0 | 99 | 0.1 | 12.4 | 0 | 2.53 | 24.8 | 8.4 |
| in the open | SHERDIL | 0 | 20 | 0 | 100 | 0.0 | 7.1 | 0 | 3.16 | 17.0 | 6.6 |
| sandbags, ducks 1.5 s after a hit | RANGROOT | 16 | 4 | 0 | 52 | 2.6 | 74.7 | 25 | 1.03 | 72.9 | 8.1 |
| sandbags, ducks 1.5 s after a hit | JAWAN | 2 | 17 | 1 | 97 | 2.0 | 47.0 | 37 | 1.22 | 86.9 | 11.4 |
| sandbags, ducks 1.5 s after a hit | COMMANDO | 0 | 20 | 0 | 100 | 1.3 | 23.5 | 49 | 1.57 | 66.9 | 8.3 |
| sandbags, ducks 1.5 s after a hit | SHERDIL | 0 | 20 | 0 | 100 | 0.6 | 16.7 | 50 | 1.63 | 47.5 | 6.7 |
| sandbags, ducks only to reload | RANGROOT | 20 | 0 | 0 | 36 | 2.6 | 78.4 | 12 | 1.02 | 58.8 | 5.7 |
| sandbags, ducks only to reload | JAWAN | 11 | 8 | 1 | 85 | 2.6 | 65.2 | 13 | 1.15 | 84.4 | 9.9 |
| sandbags, ducks only to reload | COMMANDO | 0 | 20 | 0 | 100 | 1.1 | 22.1 | 23 | 2.11 | 66.2 | 8.3 |
| sandbags, ducks only to reload | SHERDIL | 0 | 20 | 0 | 100 | 0.1 | 13.6 | 26 | 2.38 | 56.2 | 6.6 |
| sandbags, ducks at each warning | RANGROOT | 14 | 0 | 6 | 3 | 2.8 | 146.4 | 60 | 0.49 | 52.6 | 0.8 |
| sandbags, ducks at each warning | JAWAN | 5 | 2 | 13 | 14 | 3.5 | 160.2 | 69 | 0.48 | 75.3 | 1.3 |
| sandbags, ducks at each warning | COMMANDO | 5 | 6 | 9 | 43 | 3.2 | 132.7 | 73 | 0.51 | 110.1 | 2.2 |
| sandbags, ducks at each warning | SHERDIL | 3 | 13 | 4 | 72 | 2.1 | 95.8 | 72 | 0.52 | 122.1 | 3.3 |

## Cover, judged on 100 seeds

`:n027:test --tests '*CoverRun'` now plays 100 seeds on Jawan and on Commando. Twenty were too few: one more rule turned the verdict round. Both tables come from a trial join of N012, N022 (a919d5e8) and N023 (dc34790f) with N027. The second also has N024 at d2d85210, where men act on a place they know exactly from the sound of a shot. Armour of level 2.

| Player | Jawan, without N024's rule | Commando | Jawan, with it | Commando |
|---|---|---|---|---|
| In the open | 27 | 5 | 11 | 1 |
| Sandbags, ducks only to reload | 37 | 5 | **58** | **15** |
| Sandbags, ducks 1.5 s after a hit | 24 | 1 | 38 | 8 |
| Sandbags, ducks at each warning | 5 | 2 | 4 | 1 |

Without N024's rule cover was worth little, and on Commando nothing. With it cover is clearly worth it. Whoever ducks at every warning hardly wins: he fires 0.31 rounds a second, and 41 of his 100 fights on Jawan reach the end of the three minutes.

## The ladder, and how many men there are

Goal of the lead (decision 78) for the simple player: Rangroot 70 percent or more, Jawan about 50, Commando 25, Sherdil 10. Only the number of men at once and the pace of the waves may change. Trial join of sherdil-next 35ebf4bd with N023 at 71fe041e and N024 at d2d85210, 120 seeds a level, wins in percent.

| Riflemen at the start, before the level scales them | Later | Rangroot | Jawan | Commando | Sherdil |
|---|---|---|---|---|---|
| 6 (the old fight) | nobody | 89 | 33 | 15 | 6 |
| 5 | nobody | 100 | 53 | 35 | 24 |
| 4 | nobody | 100 | 84 | 52 | 42 |
| 5 | 1 after 30 s | 100 | 53 | 35 | 24 |
| 5 | 2 after 30 s | 100 | 52 | 31 | 22 |
| **5** | **3 after 30 s** | **98** | **47** | **25** | **13** |
| 5 | 3 after 15 s | 98 | 41 | 16 | 5 |
| 5 | 4 after 30 s | 96 | 38 | 10 | 5 |

- One man more at the start costs more than two men who come later. A single late man costs nothing.
- The three late men are the same on every level. Only the men at the start are scaled.
- The fight in bold was picked after thirteen trials: the eight rows, 1 more after 15 s and 2 more after 45 s (like their neighbours), the limit below in two fights, and the bandage. So it was played again on fresh sets of 120 seeds: 98, 44, 22, 11 and 98, 53, 21, 13. The reviewer's two sets at b89ef498 gave 100, 61, 24, 15 and 98, 62, 23, 13. So Jawan lies between 44 and 62.
- **Tried and dropped:** a limit on how many men may be up to fire at once. In the old fight nobody is up for 75 to 80 percent of the time in which someone fights him, one man for about 20, and more than one for 3. Only one at a time gives Jawan 39 instead of 33, and 62 instead of 53 with five men. It is not worth a new rule.
- **A bandage does not help this player.** With two bandages, used under 60 health after two seconds without a hit and with nobody in sight, he wins 86, 28, 10, 3 in the old fight, because he stands in the open meanwhile.

## Ducking at each warning

Sherdil-next at 35ebf4bd, behind sandbags, armour of level 2, wins of 100 on Rangroot, Jawan, Commando and Sherdil.

| Player | With N012's shot rule (05ce87e6) | Without it | With it and N024's d2d85210 |
|---|---|---|---|
| Ducks at each warning | 7, 5, 2, 0 | 31, 14, 12, 5 | 8, 4, 1, 0 |
| Ducks only to reload | 90, 37, 5, 0 | 90, 37, 6, 0 | 91, 58, 15, 3 |
| In the open | 76, 27, 5, 1 | 76, 27, 5, 1 | 65, 11, 1, 0 |

Whoever obeys every warning is down for 72 to 76 percent of the time, and most of his fights on Rangroot and Jawan have no end.

**That player was no person.** He pressed exactly a quarter of a second after each warning. Since decision 82 he takes 0.35 to 0.7 s, anew each time. The same rules, sherdil-next 4993ec45 with N024's rule and N012's, wins of 100:

| Ducks at each warning | Rangroot | Jawan | Commando | Sherdil |
|---|---|---|---|---|
| Reaction 0.25 s, won | 8 | 4 | 1 | 0 |
| Reaction 0.35 to 0.7 s, won | 78 | 34 | 7 | 1 |
| Without an end, before and now | 59, 9 | 41, 7 | 17, 1 | 9, 0 |
| Percent of the time down, before and now | 71, 26 | 71, 34 | 73, 47 | 72, 57 |

So most of the fights without an end came from the test player and not from the men. Obeying each warning is still worse than ducking only to reload (91, 58, 15, 3). `CoverRun` is the standing measure of all four players, and its first lines name the command.

Two trials with this player at 0ce166c6, wins of 100. Neither is in the game.

| Ducks at each warning | Rangroot | Jawan | Commando | Sherdil |
|---|---|---|---|---|
| As it is | 78 | 34 | 7 | 1 |
| Without N012's shot rule (05ce87e6) | 86 | 48 | 13 | 4 |
| A duck shorter than 2 s keeps half of the settled aim on the same man | 71 | 39 | 7 | 1 |

The shot rule costs him wins on every level. Half of the aim gives nothing that chance could not. Whoever ducks only to reload changes by 3 wins at most in both trials.

**Whose warnings he heeds matters more than how fast he is.** Until now this player ducked at every warning on the map, also from men behind a wall and while he was down already, which kept him down. `CoverRun` now shows him both ways. The same rules, with N012's shot rule and without decisions 80 and 82, wins of 100.

| Level | Heeds men he sees, `CoverRun` | Ducks only to reload, `CoverRun` | Trial player who heeds men he sees, seeds 1 to 100 | The same on seeds 1001 to 1100 | Ducks only to reload on those |
|---|---|---|---|---|---|
| Rangroot | 92 | 91 | 92 | 89 | 88 |
| Jawan | 58 | 58 | 67 | 57 | 45 |
| Commando | 24 | 15 | 33 | 23 | 11 |
| Sherdil | 2 | 3 | 4 | 5 | 2 |

So heeding the warnings one sees is as good as ducking only to reload, and better on Commando in all three rows. The trial player has the same habits with small differences in when he looks and rises, so differences of about nine wins mean little here. In `CoverRun` he is down 14, 19, 25 and 42 percent of the time, and 3, 5, 0 and 0 fights have no end. Without the shot rule the trial player wins 88, 67, 29 and 4 on the fresh seeds. What a person notices lies between the two players: the HUD is meant to mark men outside the picture too (N029.25, N029.27).

**The player `ducks` of M05** (WATCH-nights, round 3) heeds only men he sees, but also ducks at every round fired, rises soon after the last one and reacts in 0.2 to 1.0 s. With his habits and our reaction he wins 76, 34, 7 and 1 at our sandbags. So the 20, 19 and 17 of 20 in the trench come from the place and from the task, which is to hold it, and not from better ducking.

**On the newest shared state** (sherdil-next 6d3c7301 with N027, still without decisions 80 and 82) every fight is harder. Wins of 100, `CoverRun`, seeds 1 to 100:

| Player | Rangroot | Jawan | Commando | Sherdil |
|---|---|---|---|---|
| Heeds the warnings he sees | 82 | 41 | 17 | 1 |
| Heeds every warning on the map | 76 | 35 | 13 | 0 |
| Ducks only to reload | 82 | 38 | 4 | 1 |
| Ducks 1.5 s after a hit | 69 | 24 | 3 | 0 |

On Jawan 13 fights of the first player have no end, and he is down 16, 22, 32 and 49 percent of the time. The ladder gives 112, 43, 7 and 5 of 120, which is below its goal on Commando and Sherdil. It is not touched until both decisions are in.
