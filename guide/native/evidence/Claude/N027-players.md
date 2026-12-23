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
