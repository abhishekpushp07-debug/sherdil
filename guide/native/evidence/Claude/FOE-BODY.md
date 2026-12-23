# Foe bodies

`app.sherdil.actors.foe` in `native/actors` turns the world and its events into the pose of every foe at every moment. It is not a pocket of the ledger; the lead asked for it as a job of its own. It changes no rule and draws nothing from `world.rng`.

`FoeBody(id, seed).observe(world)` runs once a tick, `sample(fraction)` gives `FoeMoment(pose, placement, gun)` for a frame. `gun` is null when nothing is in his hands or beside him.

## What he does

| Moment | What the player sees | File |
|---|---|---|
| Watching | Rifle low across the body, so that a raised gun changes the outline | `Carry.kt`, `Living.kt` |
| Warning | The gun comes up and points at the soldier before the first round | `Living.kt` |
| Firing, being hit | Recoil; a hit he survives shows for about 0.4 s | `Jolts.kt` |
| Behind cover | Gun upright, over the top when he aims | `Carry.kt` |
| Lying | Gun above the ground, aslant until he warns | `Lying.kt` |
| Dying | Knees and hips give way, he comes to rest on his side, the gun slips from his hands | `Fall.kt` |
| Dying on his belly | He stays where he lies; chest and head sink, the hands open | `Fall.kt` |
| Giving up | Gun lowered and let go, open hands high within 1.1 s | `Yield.kt` |
| Tied | He sits upright, one knee up, hands behind his back | `Yield.kt` |

Everything keeps to `docs/v2/IZZAT2.md`: no blood, nobody thrown about, nobody made fun of. A man who gives up is shown with dignity.

## How it is tested

`foe/Measure.kt` measures any run of moments: joints past their limits, anything in the ground, boots sliding, jumps between frames, a gun inside the man, palms off the gun. The tests run it over many men, guns and moments. Limits have been made stricter, never wider, to get a test through; where a pose needed a limit of its own, the test says why.

What testing taught us:

| Fault | Found by | Why the tests had missed it |
|---|---|---|
| 9 of 30 men took a hand off the gun by up to 37 mm when they turned and crouched | trying 30 men in `LivingTest` | It knew one man |
| Ankles up to 34 degrees past their limit | M06's long random play | Nobody walked while looking all the way round |
| 5 of 80 men came to rest on their guns | a new stance from M09 | The search did not know fingers and boot tips |
| A gun inside a man was not noticed in 9 of 77 cases | comparing with a finer measure | It asked too few points of the gun |
| A man shot while lying slid a metre back to his boots | the lead and M05's film | The falls were built before men could lie |

## Not done yet

- **Falls:** one crumple onto the side and its mirror image. A runner's fall, the direction of the round and the man at a wall are to come. A man killed while lying down or getting up can put a boot 45 cm into the ground, and some bodies turn over in one step (up to 150 degrees, 71 frames in twelve minutes of random play).
- **Shield:** it vanishes when its bearer dies.
- **Living:** the right hand still leaves the gun for a few frames when he turns while walking, and the waist can bend up to 26 degrees too far.
- **Lying down and getting up:** the muzzle jumps. M10 builds the final hold; `Lying.kt` goes when it is there.
- **Arriving at cover:** the gun can be inside it for a few frames.
- **Still to be built:** shout with a hand signal, radio call, reload, the camp. The throw is built by M06.

The long random play is `review-bodies/long/LongTest.kt.txt` of M06.
