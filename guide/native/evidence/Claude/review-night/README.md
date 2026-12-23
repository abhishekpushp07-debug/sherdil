# Cold review of the first night, checkpoints and saves: proofs for the owners

Made on `f955f898a`. Nothing here is compiled. Each owner decides about their own files.

| File | What it is |
|---|---|
| `simple.diff` | tried repairs: a saved world in `Attempt`, the hut's name in the player's language, one `Language`, `Attempt.claim` |
| `ProbeTest.kt.txt` | which parts of the night can be saved, and what a reopened night does |
| `PayProbeTest.kt.txt` | a second won night is paid again by `ProfileStore.claim` |
| `FingersProbeTest.kt.txt` | a replay goes wrong, unnoticed, after `forgetFingers()` |

Disk part, made on `f955f898a` and rerun on `7c62ef067` of N034. Not a phone.

| File | What it is |
|---|---|
| `NightColdTest.kt.txt` | Each runs alone in a new process. |
| `NightCostTest.kt.txt` | Not a phone. One thread's processor time, in milliseconds. |
| `NightDiskTest.kt.txt` | The real first night against the real store. |
| `NightFaultTest.kt.txt` | Real saves of the first night: stopped, damaged, and opened while another is written. |
| `NightLongTest.kt.txt` | The whole night to its last step, with busy hands, and a real full disk. |
| `ProbePlayer.kt.txt` | The whole enemy, as in the real night. |
| `sync.diff` | an open during a save always gives the newest step |
| `experiment-n034.diff` | what the tests above need in the checkpoint-adapter build |

Profile part, made on `c3d1f3176` of N034.

| File | What it is |
|---|---|
| `ProfileDiskTest.kt.txt` | both profile files: stopped, damaged, on a full disk and written by several threads |
| `profile-clear.diff` | a way out when one profile file can never be read again |

Order of actions (lose, retry, save, quit, load, change of level), made on `a7693ee19` with the save code of N034 at `7c62ef067`.

| File | What it is |
|---|---|
| `offer.diff`, `OfferTest.kt.txt` | a won night is not offered again, and a new run makes the old one "another run" from its first tick |
| `resume-stand-in.diff`, `NightCodec.kt.txt` | stand-ins for saving `Night`, the counts and resuming an `Attempt`; a start for the real ones |
| `FlowTest.kt.txt`, `Host.kt.txt`, `Player.kt.txt`, `Cheats.kt.txt` | every order of the six actions, then random ones |
| `EveryTickTest.kt.txt` | every tick of a night can be saved |
| `RadioFlowTest.kt.txt` | the radio message after a load |

`WinDiskTest.kt.txt`, made on `5e061fa1` of N034: the single write after a won night, stopped at every step, and random evenings on a failing disk.

## On the real parts

Run on `claude/sherdil-next` at `aa5f536e5`, where the store of N034, the codec of N039 and the save, resume and retry of N044 are joined, with `real-parts.diff` on top. Put `RealHost.kt.txt` and `RealFlowTest.kt.txt` as `Host.kt` and `FlowTest.kt` into the tests of `checkpoint-adapter`, folder `flow`.

| What | Result |
|---|---|
| Every order of lose, retry, save, quit, load and change of level, from every step | 3,600 runs passed |
| Random evenings of 40 actions | 300 passed |
| The same on a disk that fails once or dies in the middle of any action | 600 passed, the game died 1,022 times |
| `WinDiskTest`: the write after a won night, stopped at every step | 17,572 passed |
| `WinDiskTest`: random evenings with a failing disk | 3,000 passed |

The tests check the world, the counts and the level of every opened save, that no unfinished run is lost beyond the one older place, that a won night is paid and counts for izzat exactly once, and that a retry is the checkpoint. Two planted faults in the store were both caught: a won run that pushes out an unfinished one, and a new save that goes straight over the old one.

`real-parts.diff` holds what the tests found:

- `stepOf` said 0, "the night is over", for the defence on other levels than the usual one. N044 joins it.
- `Reward.kt` did not compile. The lead has joined it.
- A small one: he goes on with an older run, quits before its next save, and is asked again whether he wants the older run. It happened in 22 of 900 random evenings. The change in `CheckpointStore` ends it, and all 138 tests of the module passed with it.

No phone has run any of this, and the players force the night from step to step instead of fighting it.

### Again with a lost profile

Run on `claude/sherdil-n034` at `408368428`. Of `real-parts.diff` it needs only the line in `build.gradle.kts` and `stepOf`, which `claude/sherdil-next` has by now. `RealHost.kt.txt` and `RealFlowTest.kt.txt` are the new ones: while the game is closed, one file of the profile is lost, or both.

| What | Result |
|---|---|
| Every order of the six actions, from every step | 3,600 passed |
| Random evenings, 650 times with a lost file or profile | 300 passed |
| The same on a disk that fails or dies, 1,186 times with a lost file or profile | 600 passed, the game died 926 times |
| The other tests of the module, with `WinDiskTest` | 144 passed |

He is no longer asked again about an older run that he has just gone on with. Without the repair of N034 for a won night that the profile does not know, 16 of the 300 evenings offered a won night again.

After a lost profile, nights won before it can be offered once more, because nobody knows that they were won. Won again, they pay nothing. That is as the README of N034 says.
