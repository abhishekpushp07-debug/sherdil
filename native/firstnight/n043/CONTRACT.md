# The radio, the fire and the ending: what the host does

Pure Kotlin, package `app.sherdil.firstnight`. Everything here reads the night and changes nothing in it. `n039/CONTRACT.md` tells how the night itself is played.

## The host loop

```kotlin
var message = RadioMessage(attempt, saved)   // saved: the number below, or null
var ending = Ending(message)

// 30 times a second
if (attempt.world.status == Status.PLAYING) {
    attempt.step(input)
    message.step()?.let(::say)
}
val cues = ending.step()                     // does nothing until the night is won
if (cues.ignition) playIgnition()
cues.phrase?.let(::say)

lostRadio(attempt.world.fragment())          // a loop at a place and a loudness, null is silence
fire(ending.fire)                            // a loop with a loudness, null is silence
draw(attempt.world.props(), attempt.view().target)
caption(message.phrase)                      // the speaker and the words, null is no caption
if (message.phrase == null) stopVoice()
ending.result?.let { show(it.counts()) }     // the result screen, asked for again and again like draw
```

## Rules

- **`Ending.step()` 30 times a second**, also after the win, when the world stands still. It counts its calls, so 60 a second would cut Guru short.
- **Stop the voice whenever `message.phrase` is null**, not only the caption. A win, a skip and a loss cut a phrase short, and otherwise two voices speak at once.
- **One `Ending` for one `Attempt`**, made before the win or right after opening a saved game. Two of them light two fires.
- **One `message.step()` for each tick.** A second call for the same tick does nothing. After a missed one the next phrase only comes a little late.
- **A retry keeps both.** He hears what he has not heard yet. **After `startOver()` make a new message without a number and a new ending**, because the old ones still hold the old attempt, and the old number would skip the fire and Guru.
- **`message.interrupt()`** when a call comes in, the headset is pulled out or the game goes to the background, and `message.resume()` once every reason is over: it does not count them. The message and the whole ending stand still, and the phrase that was cut is said again from its beginning.
- **When the game opens during a call**, call `interrupt()` again. It is not saved.
- **Save `message.heard`** with the night and give it back as `saved`. A won night that is not heard to the end lights the fire again and goes on with the first unheard phrase. A finished or skipped one shows the result at once, and so does a won night without the number.
- **`ending.skip()`** gives the result at once, during a call too. Before the win and after a loss it does nothing. The screen of a loss belongs to N044.
- `ending.ticks` is the clock of the camera. It only goes forward, and it stands still during a call and after the result.

## Which cue starts when

W is the winning tick. The phrases and their lengths are in `Phrase`.

| Cue | Starts | Ends |
|---|---|---|
| The lost radio, where it lies | on the tick the post is safe if the scout has fallen, otherwise one tick later | when he takes it, or on a loss |
| Sargana's message | on the tick he takes the radio, then 70 and 154 ticks later | after 264 ticks, on the win or on a loss |
| Ignition | W | once for each time the ending is opened |
| The fire, lower under a voice | W | with the result |
| What he has not heard of the message | W + 30 | one phrase after the other |
| Guru | W + 30 and W + 130, later by exactly the unheard phrases | W + 230 |
| The result | W + 275, later by the same | |

A call moves everything after it by its own length, and by the part of the phrase that is said again.
