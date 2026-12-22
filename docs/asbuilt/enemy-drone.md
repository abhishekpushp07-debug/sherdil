# Drone

## Numbers

Health 9, speed 125 px/s, radius 9 px and zero touch damage match `drone: numbers match design`. The mission scale matches `drone: health table`.

## Brain

The Drone crosses solid cover. At 64 px it stops and sets a 0.8 s fuse. A hit on approach can prevent arming. See `drone: brain one`, `drone: brain two` and `drone: brain three`.

## Look and sound

On 2026-12-22 the dark X, four rotors and offset shadow were sharp, centred and unchanged in the second sprite export. The 3D armed light follows the bobbing hull. The sound map covers hits and falls.

## Performance

The best of six samples with 200 aircraft measured 2.484 ms p99 and a 0.423 ms mean. The first three ran over 4 ms during concurrent rendering.

## Differences

The active lamp is larger and brighter than its idle state. Frame 5 of 12 in mission 11 shows it at tick 2703. An existing blast can persist after the Drone disappears.
