# Sherdil | Moonlit Pass

## V005.10 · Native motion

The Mission 5 bot plays seed 1999 from the beginning with the expected loadout. The camera follows the actual soldier as he moves between the wire, the truck and the trees. It draws ticks 900 through 1157 inclusive at 30 frames per second. The film follows revision 96db1d79. The later work on hip rotation, stance, sight geometry and ejection is visible in the game.

A 19-tick centered window filters only the tracking position. The camera starts 4.26 m from the path, draws back to about 8.4 m, and closes to about 4.5 m. Both boots and the top of the helmet stayed inside all 258 frames. The capture hides the HUD and health bars. Every frame uses the original simulation, native 3D pose, terrain, sky and lighting. The offline capture does not measure play speed.

| Tick | Seconds | Observed event | Scene draws |
| --- | ---: | --- | ---: |
| 900 | 0.000 | Tracking begins in moonlight | 26 |
| 906 | 0.200 | Rifle flash in profile | 25 |
| 959 | 1.967 | Final dark frame before the flare | 22 |
| 960 | 2.000 | The flare lights the valley | 33 |
| 1000 | 3.333 | Squad and foreground wire in the wide shot | 39 |
| 1125 | 7.500 | Half a second of light left | 34 |
| 1140 | 8.000 | Moonlight returns | 33 |
| 1157 | 8.567 | Final pose | 30 |

The independent pilot pass matches the inputs, positions, yaw, health, kill count, flare and living enemy count of the full render. The raw frame hashes are all distinct.
