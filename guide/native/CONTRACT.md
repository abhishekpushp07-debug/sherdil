# Native integration contract

**Proposal for N001 and N002.** The interfaces, versions and commands below are starting points. No native build, device result or release approval is claimed. Follow the active pocket in `phases/`, with phase ownership and permitted paths in `owners.csv`.

## Work in parallel

| Area | Maintainer | Boundary |
|---|---|---|
| `native/` Android build, app and UI | Codex | Own root Gradle settings, Android lifecycle, touch, camera, Filament integration and presentation. |
| `native/rules/` | Claude | Own a standalone Kotlin/JVM build with its own settings, wrapper, world state, shared value types and CPU tests. |
| `native/terrain/` | Codex | Provide ground heights, surface IDs, collision geometry, ray queries and matching render meshes. |
| `native/actors/` | Claude | Provide the rig, sockets, animation and interaction poses. Keep per-actor joint state independent. |
| `native/ai/` | Claude | Read permitted observations and remembered facts. Return ordered decisions to the simulation. |

Keep dependency arrows pointing toward the pure rules contracts. Inject terrain queries and AI decisions through narrow interfaces. The host composes implementations. Android, Filament handles and frame clocks stay outside rules. Codex can use a recorded pose sequence while Claude uses a flat yard, stair and scripted contacts on the JVM. Replace each fixture with its real provider at integration and replay the same inputs. Mark fixture results explicitly.

## Start and pin the build

Try JDK 17, Gradle 8.9, Kotlin 2.1.21, Android Gradle Plugin 8.7.3 and compile SDK 35 as a **candidate**. Confirm plugin compatibility and native dependency requirements on a clean build before locking the tuple. N001 owns Android API and ABI decisions. Select matching Filament, gltfio and host material compiler releases together and verify material loading and JNI on the selected ABI.

Claude runs `cd native/rules && ./gradlew test` independently. Codex runs the Android wrapper from `native/`. Pin both wrapper distributions and checksums. Give the standalone rules project stable Gradle coordinates. Codex can include it with `includeBuild("rules")` once its tests pass. The Android wrapper drives composite builds, so verify both entry points after any version change. Keep gameplay offline and native.

## Exchange values at 30 Hz

Illustrative Kotlin types, subject to the N002 tests.

```kotlin
data class PointM(val east: Double, val south: Double, val up: Double)
data class TickInput(val tick: Long, val east: Double, val south: Double, val holdFire: Boolean)
data class ActorPose(val id: Long, val feet: PointM, val facingRad: Double, val surfaceId: Long)
data class EventKey(val tick: Long, val ordinal: Int)
```

- The host converts stick and camera input to world directions. Record held values and discrete press edges against simulation ticks. Consume each edge once. One second of play advances 30 fixed steps regardless of display rate.
- With tick `t` next, apply input `t`, resolve systems in `docs/v2/ORDER.md` order and publish snapshot `t + 1` with events from `t`. Freeze the terminal result. Rendering interpolates two completed snapshots. A repeated frame cannot repeat a shot, sound or inventory transfer.
- Validate unique authored IDs. Allocate new entity IDs monotonically above placed IDs. Key events by run, tick and ordinal, with fresh playback ownership after restore. Retain source, position and material at emission. Deliver every completed tick's events even when the display skips a snapshot.
- Publish immutable views backed by owned copies or buffers retained until readers release them. Never mutate a published list or vector through an alias. Keep simulation state private.

## Align the world and the rig

Use metres. Map east, south and elevation to right-handed Filament `(X, Y, Z) = (east, up, south)`. North is −Z. Measure heading clockwise from north in radians. The forward vector is `(sin θ, 0, −cos θ)`. Rotate the imported glTF actor once into the agreed local forward axis and anchor the root between the soles. Convert to float at the rendering boundary.

At east 12, south 8 and elevation 3, the rendered root is `(12, 3, 8)`. Facing east points along +X. Check the inverse within 1 mm. Use the same terrain triangles, floor ID and stair links for collision, sight and foot placement. Compare terrain picks within 1 cm and the standing eye within 2 cm. Measure the helmet crown separately. Drive poses and weapon contacts from resolved motion and action events.

## Integrate one change at a time

Import authored tuning from `design2/` into validated typed data. Record source hashes and units. Use TypeScript revision `fb23b099` solely for CPU reference fixtures. Compare seed, ordered inputs, source revision, end tick and fingerprints. Investigate the first divergent tick before changing a reference.

Use separate checkouts of `claude/sherdil-native` and `codex/sherdil-native` based on `sherdil-2`. Hand off small commits with the pocket ID, affected interface, real proof and downstream check. Propose shared changes with a failing example for the owning maintainer. Codex reviews integration. Preserve existing work and keep merge, signing and distribution decisions separate. Physical phone and owner evidence remain pending until genuinely obtained.
