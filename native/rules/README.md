# Sherdil rules

The game's rules in plain Kotlin, with no Android and no graphics. The same seed and the same controls always give the same run.

| Command | Use |
|---|---|
| `./gradlew test --tests '*StepTest'` | One test class. Name only what the change touches. |
| `./gradlew play --args="range 1-10 random 1800"` | One row for each seed. |
| `./gradlew golden` | Compares the canonical replays. Gradle skips it when neither the rules nor `golden.txt` changed. |
| `./gradlew goldenRecord` | Records them again. Do this only when a rule changed on purpose, and say why in the commit. |
| `./gradlew bench` | Fails when a step of the crowd takes 4 ms or more at p99. |
| `./gradlew killTime --args="--check --vest 2"` | Hit rate and time to kill of every gun at three distances, against the authored tables. `--check` fails on a difference above 10 percent. |
| `./gradlew armour` | Draws health, vest and helmet before and after two hits into `build/armour.png`. |

Set `LC_ALL=C.UTF-8` if the compiler reports an unmappable file name.

`Rules` holds one list of rules for each stage in [ORDER.md](../../docs/v2/ORDER.md). A module adds its own with `Rules.BASE.with(stage, rule)`, keeps its state in `World.parts` and reports what happened with its own `Event` types.
