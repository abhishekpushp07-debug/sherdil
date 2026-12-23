# The radio, the fire and the ending: what the host does

Pure Kotlin, package `app.sherdil.firstnight`. Everything here reads the night and changes nothing in it. `n039/CONTRACT.md` tells how the night itself is played.

## The host loop

```kotlin
// a new night, also after startOver(), which gives the new attempt
var number = Random.nextLong()               // never one that was used before
pay(profiles.begin(number))                  // when it throws, ask again before the first tick
var saves = StepSaves(records, mode, number, step = 1)
// or a save that he goes on with
var number = found.header.attempt
pay(profiles.resume(number))                 // when it throws, let him play
var saves = StepSaves(records, mode, found.header)
// then, for both
var message = RadioMessage(attempt)          // before the first tick and the first save
var ending = Ending(message)
var won: Won? = null
var fingers = attempt.world.forgetFingers()  // for a run log, and for the slot of an opened save, see n039/CONTRACT.md

// 30 times a second
if (attempt.world.status == Status.PLAYING) {
    attempt.step(fingers.input(touch))
    // saves.afterTick(...), only while he still plays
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

// away from the play loop: once when ending.result is first there, and never on the winning tick
if (ending.result != null && won == null && attempt.slot != SaveSlot.PRACTICE) {
    val best = Best(...)                     // result.ticks and world.options.difficulty
    won = profiles.win(number, scenario.id, best) { izzatAfter(it, attempt.deeds) }    // when it throws, ask again in a second
    pay(won.pay)
}
won?.let { attempt.izzatLine(it.counted, it.later) }   // the line under the counts
```

## Rules

- **`Ending.step()` 30 times a second**, also after the win, when the world stands still. It counts its calls, so 60 a second would cut Guru short.
- **Stop the voice whenever `message.phrase` is null**, not only the caption. A win, a skip and a loss cut a phrase short, and otherwise two voices speak at once.
- **One `Ending` for one `Attempt`**, made before the win or right after opening a saved game. Two of them light two fires.
- **One `message.step()` for each tick.** A second call for the same tick does nothing. After a missed one the next phrase only comes a little late.
- **A retry keeps both.** He hears what he has not heard yet.
- **`message.interrupt()`** when a call comes in, the headset is pulled out or the game goes to the background, and `message.resume()` once every reason is over: it does not count them. The message and the whole ending stand still, and the phrase that was cut is said again from its beginning.
- **When the game opens during a call**, call `interrupt()` again. It is not saved.
- **An `Attempt` that is won when its ending is made** lights the fire again and goes on with the first unheard phrase. A finished or skipped one shows the result at once, and so does one without the note of what he has heard.
- **`ending.skip()`** gives the result at once, during a call too. Before the win and after a loss it does nothing. The screen of a loss belongs to N044.
- `ending.ticks` is the clock of the camera. It only goes forward, and it stands still during a call and after the result.

## Saves and the win

Read `native/checkpoint-adapter/README.md` first. It holds the rules for the files, the attempts and the payment. Here is only what this night adds.

- **Every new night gets everything new**, also after `startOver()`: a number, `begin`, `StepSaves`, a message, an ending and `won = null`. A won number is over, so a save under it is never offered. A night without `begin` is never paid. Practice needs no `begin`.
- **A night from a save keeps its number**, and `resume` makes it the one that began last. Without it the save may be offered as an older one the next time.
- **What he has heard is saved by itself**, in `attempt.sitting.notes`. So make the message before the first save: the night is saved on the very tick he takes the radio, and without that note a radio he carries already has said its message.
- **Save when `StepSaves` says so**, with `attempt.sitting`: on the tick of the pickup, and after each retry. A game closed after that is back at the pickup, with the radio, and hears what that save does not know as heard. On the level Sherdil and in practice there is no save, so a closed game begins the night again. There a game closed before `win` has answered loses the won night.
- **A won night cannot be saved.** `Records` refuses it. A game closed in the ending is back at the pickup too: he lights the fire again and hears whatever that save does not know as heard. That is the whole story, unless he had lost and tried again.
- **`forgetFingers()`** after opening and after a retry, before the first tick. An old finger then neither takes the radio nor goes on lighting the fire: that hold begins at one. It changes nothing in what he hears.
- **Call `ProfileStore.win` when `ending.result` is first there**, whether the ending ran out or he skipped it. From then on that night is not offered again, so a call on the winning tick would take the rest of the story from a game closed in the ending. `CheckpointStore` needs `profiles::open` for this. The host deletes no save itself: once `win` has answered the old save is not offered any more, and while `win` throws it must stay.
- **Pay whatever `win`, `begin` and `resume` return.** When `win` throws, ask again about once a second until it answers, and never on the play loop, because each try waits for the disk. Go on with the old number and its deeds even if he begins a new night meanwhile. The answer for the old night goes to `pay` only, and never into the `won` of the new night. Until it answers there is no izzat line. A result that is opened again may ask again: it gets the same `counted` and `later` and is never paid twice.
- **`best`** is the time and the level of the whole sitting: `result.ticks`, which counts the lost tries too, and the level of the night.
- **No call for practice, a loss or a night he leaves.** `ending.result` is null after a loss and while he plays, but a won night of practice has one, so look at `attempt.slot`. `win` writes the reward of the mission itself, so never `claim` that one too: then `win` finds it paid and leaves the izzat out.
- **`attempt.izzatLine(won.counted, won.later)`** is one short line for under the counts when another night of this mission counted and this one did not, or null. A night that the profile does not know, because `begin` failed or the profile was lost, gets no line.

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
