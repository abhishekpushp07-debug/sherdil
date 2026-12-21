# P004 Determinism guard

## Why
The same mission and the same moves must always end the same way, or replays, records and bug reports cannot be trusted. Tests catch any change that breaks this as soon as it happens.

## Stories
1. As a player, I want a retry to feel fresh but fair so that luck differs while the rules stay the same.
2. As the builder, I want any difference between two equal runs to fail a test so that bugs can be replayed.
3. As the owner, I want clocks and device randomness kept out of the rules so that records can be checked.

## Success
- Every mission run twice with the same seed ends identically.
- A change in the order of game events is noticed by a test.
- The rules contain no clock and no device randomness.
- Each new attempt at a mission gets a different seed.

## Not in this phase
- No replay recording or saving of attempts.
- No change to how any mission plays.
- No promise that two different browser engines match exactly.
