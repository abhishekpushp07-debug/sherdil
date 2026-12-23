# A foe throws: half done

`throw-on-66ab1d541.patch` goes on `claude/sherdil-n007` at `66ab1d541`: `foe/Throw.kt`, its tests and the call in `FoeBody.kt`. 590 tests of `actors` and `cues` passed with it. Three of `FrontTest` failed, and the same three fail on `claude/sherdil-next` at `bfcaf65f0` without it.

Standing and crouched it works in the tests: the arm goes back for the 36 ticks of the warning, the palm is at the start of the grenade within 2 cm, no joint passes its limit, and the legs do not change.

What is missing:

- A throw that begins while he lies: the arm jumps while he gets up. In 72 real throws nobody counted how often that happens.
- When he dies or gives up with his arm back, the gun swings out of his left hand. `left-hand.patch` is a trial for an older commit, and its part in `Yield.kt` does not apply any more.
- The grenade itself has no place in `FoeMoment`. It should leave from `THROWN_FROM` at `sample(1.0)` of its first tick.
- Nobody has looked at the movement as it is now. `ThrowLook.kt.txt` draws it.
- For a hit during the throw the test allows a harder jerk than at first: 1.0 more than the hit alone, and 1.5 in the tick of the release, instead of 0.5.
