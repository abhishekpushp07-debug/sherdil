# Sniper

## Numbers
The test `sniper: levels match design` covers all eight rows.
The 60-second single-target range measured 20.00 damage per second against the level-one reference of 20 and 133.17 against the level-eight reference of 131. Both are within 15%.

## Behaviour
The tests `sniper: level 8 pattern` and `sniper: the line hurts everything on it` check three target selections, deterministic ties and instant damage along the line.

## Look and sound
The overhead range images at levels 1, 4 and 8 showed one, two and three pale yellow 4 px lines leading through the targets. The lines fade over 0.18 seconds. Data selects the rail cue with silent impacts. Both card sizes show the raised scope.

## Performance
Three 200-opponent runs had p99 values of 5.867, 6.071 and 3.067 ms. The best passed the four-millisecond simulation budget. Two exceeded it during concurrent work. Sustained device performance remains unverified.

## Differences
Acquisition requires a visible target strictly inside range. A line that has already fired can also overlap another target outside visibility or whose centre is slightly farther away. The test `sniper: range and night limit` covers both cases.
