# INSAS

## Numbers
The test `insas: levels match design` checks the eight rows.
The 60-second single-target range measured 20.85 damage per second at level 1 against 21 in the table, and 308.40 at level 8 against 360. Both are within 15%. The three-target measurement of 513.20 includes extra hits on two more dummies.

## Behaviour
The nearest visible target starts a burst, and an empty field starts a short retry. The tests `insas: level 8 pattern` and `insas: a round stops after piercing` check all three rounds and the limit of one hit plus three more.

## Look and sound
The range images for levels 1, 4 and 8 showed one, two and three short orange streaks with pale cores. The 5 px width and 22 px trail in the overhead view match the design. The data selects the fire cue and no impact cue or vibration.

## Performance
In three Mission 8 crowd runs with 200 enemies, the best simulation p99 was 2.658 ms. This excludes graphics and audio.

## Differences
The table increases burst size at levels 3 and 7. The weapon description says 4 and 8. The game follows the table. Fixed steps and travel time reduce the measured output. The pictures show the overhead range, while the 3D field projects the streaks into the scene.
