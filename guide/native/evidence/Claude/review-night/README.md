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
