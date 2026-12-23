# Cold review of `native/ai`: proofs for the owners

Nothing here is compiled. Each owner decides about their own files.

| File | What it is | Made on |
|---|---|---|
| `repairs.diff` | tested repairs where two phases meet (N022, N023, N024, N025, N039) | `17759bfd` |
| `MeetSmallTest.kt.txt` | one small failing test for each of those finds; goes in the tests of `native/ai/n027` | `17759bfd` |
| `MeetTest.kt.txt` | random runs of the whole chain that name whoever moves a man; a probe, not a gate | `17759bfd` |
| `MeetNightTest.kt.txt` | the same over first nights with N039's orders | `17759bfd` |
| `ReviewBlindTest.kt.txt` | N023: blind misses fly through walls | `749e922e` |
| `ReviewEdgeTest.kt.txt` | N025: men half off the map at an edge entry | `749e922e` |
| `simpler-1.diff` | the wall repair and geometry written more than once; 39 lines fewer | `749e922e` |
| `simpler-2.diff` | guns, "takes part" and blast numbers written more than once; 47 lines fewer | `749e922e` |

With `repairs.diff`, N025's `ChainTest` "a real fight runs from the first sighting to calm" fails because of the
part in `Combat.kt`. Take the other parts first. Golden fingerprints may change.
