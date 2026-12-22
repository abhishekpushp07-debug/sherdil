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

## V005.11 · Sound

The audio pass uses the mission event stream, 31 boot contacts, wind and the game mixer. The offline Web Audio graph ran from the start to carry earlier sounds through the cut. The extracted section runs from 30.000 to 38.600 seconds. It has 82 voice starts and 412,800 mono samples at 48 kHz. The flare sound starts at 2.000 seconds in the clip. Short 50 ms and 150 ms fades protect the beginning and end from clicks. One gain adjustment applies to the entire clip.

## V005.12 · Encoded film

Sherdil-Night.mp4 is an offline review file separate from the game download. It uses H.264 High, Rec. 709 at 720 × 1280, with mono AAC. Both streams start at zero and last 8.600 seconds. All 258 decoded frame hashes are distinct. Peak audio measured −1.4 dBFS and mean audio measured −23.8 dBFS. The [verification record](moonlit-pass.json) identifies the export, source trace, audio, capture scripts and streams.

## Second capture after the turn update

V006.05 compares the same 258 frames of the initial patrol with revision `9b3a4924`. The original seed, camera, inputs and health agree throughout. See the [comparison](patrol-comparison.json) and [motion measurements](turn-analysis.json). Results below cover only ticks 900 through 1157.

| Measurement | Original | Updated |
| --- | ---: | ---: |
| Maximum soldier turn per tick | 116.84° | 37.82° |
| Maximum first ally turn per tick | 118.03° | 17.19° |
| Mean soldier sole drift per consecutive contact pair | 251 mm | 72 mm |
| Mean first ally sole drift per consecutive contact pair | 241 mm | 65 mm |

All 19 INSAS shots matched the simulated bearing within 0.001°. Each soldier still has ten consecutive flat-contact pairs with more than 75 mm of slip. These measurements use a reference plane. A toe pivot and a flat sole are measured separately.

V006.06 rebuilt the sound against the updated contacts. The capture passes every weather step to `playWeather`, including the flare at tick 960. This keeps the illumination and onset of the sound aligned at 2.000 s. There are 30 contact cues in this interval and 81 sound starts in all. Decoded peak level is −1.6 dBFS.

V006.07 verified the [encoded patrol](patrol-media.json). Both streams begin at zero and end at 8.600 s. All 258 decoded frames are distinct. The cloud file `Sherdil-Patrol-Night.mp4` contains 720 × 1280 H.264 at 30 frames per second and mono AAC at 48 kHz. Its SHA-256 is `3532f57eedecd0b9647e97d05c4f78ecc6e447a03cce037c1487bc7192caf0f7`. The offline game does not include the movie.
