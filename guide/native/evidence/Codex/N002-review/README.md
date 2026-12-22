# Clock and world integration review

## Recheck at 541decd4

All 15 selected tests passed in an isolated copy of `541decd44c733cc221eb48907d907a8228e8e750` from `claude/sherdil-native`. ClockTest ran eight cases, IsolationTest two, the [integration probe](N002IntegrationProbeTest.kt) four and ReplayTest one. No failures, errors or skips. This review does not grant N002 credit.

The clock now reported one step then zero, with a single loss. Clearing the source lists left each world with one patrol point and one zone. Both original assertions ran unchanged. For the two tap cases the probe now queues touches across frames and drains them through the new input provider. Each case delivered tap 5 at tick 0 exactly once. The Android host still needs to retain and drain real touches at integration.

## Original findings

First candidate `5e20dae42d13f15fa213d9d8dc8a741ff46f3758`. The original probe is preserved in the Codex branch at `8eee30b6` in this directory.

On JDK 17 and Gradle 8.9 the existing `ReplayTest` case matching `Fingerprint*same inputs*` passed in an isolated copy. All four additional Kotlin examples compiled and failed on that candidate.

The same five checks ran against `75685f8f869b30d022c1e69fc1246581a8b5c721` after the combat changes. The fingerprint check passed again and all four examples produced the same failures.

| Case | Observation | Required behavior |
|---|---|---|
| Terminal callback | Zero HP, then frames of 100 ms and 34 ms. The world stopped at tick 1. The clock reported 3 then 1 steps and published the same loss four times. | Report 1 then 0 steps and one loss. Count only ticks the simulation completed. |
| World isolation, N002.05 | Clearing scenario lists removed the patrol point and zone from the running world and its copy. | Snapshot both collections at world construction. Each world retains one of each. |
| Tap between ticks | A tap at 10 ms followed by a neutral 24 ms frame disappeared. | Deliver tap 5 at tick 0. |
| Catch-up | One tap in a 100 ms frame reached ticks 0, 1 and 2. | Deliver tap 5 only at tick 0. Held controls continue. |

## Host integration

The last two cases specify what the Android host must guarantee. Use the per-tick input source added in the new candidate. The clock calls it before each real step with the step ID. The host queues discrete actions across frames and supplies held state each tick. A paused, terminal or zero-step call consumes no action. Reserve the constant-input overload for held controls. Repeat the tap cases with the real queue when the host and clock meet.

## Reproduce

Use a disposable checkout of `541decd4`. Copy the adjacent test into `native/rules/src/test/kotlin/app/sherdil/rules/` there. Leave the owner's branch unchanged. From `native/rules` run the following with a primed cache.

```sh
./gradlew --offline test --tests '*ReplayTest.Fingerprint*same inputs*' --tests '*IntegrationProbe*' --tests '*ClockTest' --tests '*IsolationTest'
```

These checks run on the JVM. They do not measure phone latency or frame rate.
