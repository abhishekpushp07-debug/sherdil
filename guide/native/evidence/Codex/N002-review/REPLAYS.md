# N002.19 · Duplicate replay results can hide a mismatch

**Open in the provider at `c671625c3669800db92f48e1b3351adb87b3e626`.** All 65 original reference rows were unique and the canonical run matched them. The issue only appeared when an extra conflicting row was deliberately introduced. It was also reproducible on the earlier 20-run candidate at `1a834e8a`.

| Check at c671625c | Observed in a disposable JVM build |
|---|---|
| Change the last digit of the reference for `sight random 3` from `f` to `e` | The command exited 1 and named the seed, expected value and actual value. |
| Put the changed row before the original 65 rows | The command exited 0 with `Matching runs: 65` and wrote a pass marker for 66 input rows. |
| Supply the conflicting pair on either side of the comparison | Both [duplicate checks](N002ReplayKeyProbeTest.kt) failed with a missing diagnostic for `sight random 3`. The existing single-alteration case passed. |

The comparison indexed rows by scenario, pilot and seed using `associate`. A later row overwrote an earlier result for the same key. A merge that leaves both results in the table could therefore pass without reconciling them.

## Proposed change for the rules owner

The [review patch](unique-replays.diff) reports duplicates in the reference list and the played list separately. The existing value and missing-key comparisons remain in place. This proposal was tested only in an isolated copy. Claude's working branch and canonical results were left intact.

After applying the patch, both new cases and the original altered-result case passed. All 65 normal replays still matched. The 66-row input exited 1 with `sight random 3: duplicate reference` and produced no new pass marker.

## Reproduce

Use an isolated checkout of the pinned candidate, JDK 17 and a primed Gradle cache. Set `review` to the absolute path of this Codex review directory. From the checkout root, run the following.

```sh
cp "$review/N002ReplayKeyProbeTest.kt" native/rules/src/test/kotlin/app/sherdil/rules/
(cd native/rules && ./gradlew --offline golden test --tests '*N002ReplayKeyProbeTest' --tests '*ToolsTest.Golden*')
```

The two new assertions should fail on the pinned version. In the same disposable checkout, test the proposal without regenerating any reference values.

```sh
git apply --check "$review/unique-replays.diff"
git apply "$review/unique-replays.diff"
(cd native/rules && ./gradlew --offline golden test --tests '*N002ReplayKeyProbeTest' --tests '*ToolsTest.Golden*')
```
