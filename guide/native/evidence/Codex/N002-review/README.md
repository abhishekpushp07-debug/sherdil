# Clock and world integration review

Candidate `5e20dae42d13f15fa213d9d8dc8a741ff46f3758` on `claude/sherdil-native`. This is an open integration review. It grants no pocket credit. The N002 maintainer owns changes to the rules.

On JDK 17 and Gradle 8.9 the existing `ReplayTest` case matching `Fingerprint*same inputs*` passed in an isolated copy. All four additional [Kotlin examples](N002IntegrationProbeTest.kt) compiled and failed on that candidate.

The same five checks ran against `75685f8f869b30d022c1e69fc1246581a8b5c721` after the combat changes. The fingerprint check passed again and all four examples produced the same failures.

| Case | Observation | Required behavior |
|---|---|---|
| Terminal callback | Zero HP, then frames of 100 ms and 34 ms. The world stopped at tick 1. The clock reported 3 then 1 steps and published the same loss four times. | Report 1 then 0 steps and one loss. Count only ticks the simulation completed. |
| World isolation, N002.05 | Clearing scenario lists removed the patrol point and zone from the running world and its copy. | Snapshot both collections at world construction. Each world retains one of each. |
| Tap between ticks | A tap at 10 ms followed by a neutral 24 ms frame disappeared. | Deliver tap 5 at tick 0. |
| Catch-up | One tap in a 100 ms frame reached ticks 0, 1 and 2. | Deliver tap 5 only at tick 0. Held controls continue. |

## Interface proposal

The last two cases specify what the Android host must guarantee. The current clock accepts a single frame input. Add a per-tick input source called exactly once before each real step, with the step's tick ID. The host queues discrete actions across frames and supplies held state each tick. A paused, terminal or zero-step call consumes no action. Keep the simple input overload for constant controls. Wire the two tap probes through the agreed queue when the host and clock meet. Test the terminal and collection fixes directly in the standalone module.

## Reproduce

Use a disposable checkout of the candidate. Copy the adjacent test into `native/rules/src/test/kotlin/app/sherdil/rules/` there. Leave the owner's branch unchanged. From `native/rules` run the following with a primed cache.

```sh
./gradlew --offline test --tests '*ReplayTest.Fingerprint*same inputs*'
./gradlew --offline test --tests '*IntegrationProbe*'
```

These checks run on the JVM. They do not measure phone latency or frame rate.
