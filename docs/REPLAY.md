# Replays

## What the log records

- `v` is the packed format version. The current version is `1`.
- `mission` selects the mission, and `seed` initializes its random sequence.
- `loadout` lists the starting weapon, passive and companion IDs.
- `end` is the final simulation tick.
- `entries` stores the movement changes and upgrade card choices. Before packing, each entry has a tick, two stick axes and a card index. The card index is `-1` for a movement entry.

Each stick axis is snapped to one-sixteenth steps from −1 to 1. The log records a movement entry when the snapped pair changes. Playback starts with a neutral stick and holds the last pair until it reads another movement entry.

## Packed format

The file is JSON with the entries stored as one string. The alphabet is `ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_`, with each character representing its position from 0 to 63. Each code starts with two characters. Short gaps of three through 34 ticks use a third character. An explicit gap adds three characters and counts ticks since the previous entry, which starts at tick −1.

| Code | Meaning | Tick gap |
| --- | --- | --- |
| `0`–`1088` | Movement on the 33 × 33 stick grid | One tick |
| `1089`–`2177` | Movement on the same grid, with `1089` added to the movement code | Explicit gap |
| `2178`–`2180` | First, second or third upgrade card | Explicit gap |
| `2181`–`3269` | Movement code plus 2181 | Two ticks |
| `3270`–`3814` | Read one more character. Subtract 3270 from the two-character code, multiply by 64 and add the final digit. The remainder upon division by 1089 is the movement code. | Integer quotient plus three, up to 34 ticks |

For a movement code, multiply the horizontal axis index by 33 and add the vertical axis index. Each axis index is 0 at −1, 16 at neutral and 32 at 1.

## Record and play

```sh
node tools/replay.ts record 1 1999 out/m1.replay
node tools/replay.ts play out/m1.replay
```

Compare the fingerprints printed by the two commands to check that the replay reproduced the recorded result.

Use the same rules version for recording and playback. Changing the rules can change the result even when both builds use packed format `1`.

## Measured file sizes

Each row uses seed 1999, the mission's expected loadout and the complete run. We recorded each file with the command above, counted its bytes on disk, and compared the recorded and played fingerprints.

| Mission | Seconds | Bytes | Fingerprints match |
| --- | ---: | ---: | --- |
| 1 | 180 | 8,363 | Yes |
| 6 | 210 | 12,568 | Yes |
| 8 | 300 | 10,750 | Yes |
| 10 | 450 | 19,861 | Yes |

Mission 8 has 9,730 bytes to spare at five minutes. Mission 10 is the largest, 619 bytes below 20 KiB (20,480 bytes). It originally used 25,864 bytes. The short-gap extension preserves every input and can read earlier explicit gaps. Earlier readers cannot decode the extension. A single gap longer than 262,143 ticks is outside this format. The size measurements apply to these four runs.
