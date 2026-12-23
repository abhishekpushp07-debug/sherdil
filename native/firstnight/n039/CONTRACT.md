# The first night: how it fits together

Pure Kotlin, package `app.sherdil.firstnight`. `n039` holds the mission, the map and the outcome. `n041` adds the armoury and the two devices. `n043` adds the radio, the roof and the ending.

## What the host calls

```kotlin
val night = FirstNight.attempt(seed, options, slot)  // M20's, beside N044. Start kit and mission state included
night.step(input)        // one tick
night.world              // draw it, and read its events
night.view()             // step, its text, target, metres, seconds left, hut health, spots, the Uthao button, goals
night.retry()            // Rangroot, Jawan and Commando: the last step. Sherdil: the whole operation. Only after a loss.
night.run                // 0, then 1 more for each retry
night.sitting            // what a save keeps beside the world
night.result()           // when the run has ended: grade, counts, deeds and goals
izzat = izzatAfter(izzat, night.deeds)  // once, after a won night
night.startOver()       // a new Attempt from the beginning: same mission, rules, seed, options and slot
```

`Mission.start(seed, options)` gives a bare `World`, and `Rules.withMission()` adds the mission's rules to any others. Add it last, because it judges the tick when everyone's health is final. `Night.of(world)` is the mission's `Part` and knows its `Mission`.

`mission.content` is one number for all that the mission adds to its map: steps, places, times, groups and the place of the hidden thing. A save or a log with another number belongs to another edition of the night. The words do not count.

**Levels.** Hosts always pass the mission as it was written, never a scaled one. `start`, `replay` and an opened save give it the men of their level themselves, through `mission.atLevel(seed, difficulty)`. `content` is one number for all levels, so a host needs one `Place`. `Night.of(world).mission` has the men of this night. Guards, south, south-east and west are 2, 3, 4, 3 men on Rangroot, 2, 4, 5, 4 on Jawan, 2, 5, 6, 4 on Commando and 3, 5, 6, 5 on Sherdil. The scout with the radio always comes. A save goes on with the men of its own seed and level.

**Saving.** `NightCodec(mission)` saves the night's facts, and `SittingCodec` what he did in this attempt: retries, the counts of the result, and `night.sitting.notes`, where other modules may remember something through a retry. `Records` gets the first among its codecs, the second as `sittings`, and `mission.place()` as the place. `Attempt(mission, rules, opened.world, opened.sitting as Sitting, slot = slot)` goes on with a save, and its retry point is the opened world. The save does not know its slot, so the host must say it, or a practice night would pay izzat. Always give `night.sitting` to `StepSaves` as well: a save without it opens with a sitting of null. An old save still opens after walls, guards or loot of the map were changed, and goes on with the old ones. Everything works without saving too.

**Fingers.** A finger that was down before a retry or an opened save does not count: a hold begins again at one, and a press needs a new finger. `Attempt` sees to that at the first tick, and until then its world is exactly the checkpoint, so a host captures it for the save before that tick. The host still calls `forgetFingers` once after a start, an opened save and a retry, and takes the controls of every tick from its answer, because hold fire and hiding without a finger are kept there. While a run log is recorded it is `recorder.forgetFingers(world)`, because the recorder cannot see what `Attempt` does, and otherwise `world.forgetFingers()`. A second call changes nothing. The host also leaves out every finger that was already down, until it lifts (README of checkpoint-adapter): `Attempt` cannot tell a held button from a new press, so it would take the radio or a thing from the ground.

`mission.replay(log, rules)` plays a log from the right start. `InputLog.play` starts from the bare map with the wrong kit.

`FirstNight` is the night of the player in one place: its mission with the door of the armoury, its rules and its codecs. Hosts use it and nothing else. `Attempt(chowki7(), NIGHT_RULES, seed)` is the same night without the door, for the tests of this module.

**The armoury door** (N041) is not in `chowki7()`. `nightWithDoor()` gives mission and rules together, for the attempt and for its replay, and `FirstNight` uses both. On that map with other rules nobody could ever go in. `DoorOpened(door, kicked)` tells the sound and the picture that it opened.

## Decisions

| Question | Answer |
|---|---|
| Which button places a device, takes the radio and lights the fire? | The one that picks things up. Everything the player can use has an id, and holding the button sends `Input.take = id`. No new input field, so replays already carry it. When two things are in reach the nearer one gets the button. |
| When does each step end? | Reach: within 3 m of the armoury marker. Plant: both spots filled, 60 still ticks each, or 60 seconds gone. Defend: 210 s with the hut standing, and both spots filled or nobody left who attacks. Collect: the named radio only. Mark: on the roof, within 2 m of the fire, 90 ticks held still and unhurt. A roll breaks both holds, the device and the fire. |
| What if the 60 seconds run out? | The encounter starts once. The empty spots stay usable, and at 210 s the clock waits at zero, with the hut still in danger, until they are filled or until no man of the groups still attacks. Whoever has fallen, given up or run away does not. `MarkOpen` comes once, on the tick the clock begins to wait, for a voice. |
| Who loses? | The soldier at 0 health, or the hut at 0. A loss always beats a success on the same tick. Each hostile within 4 m of the hut's walls costs it 4 health a second. |
| Which floor is he on? | The mission keeps `Night.floor`. The stairs change it. Below the fire he is on the ground floor, whatever the map distance says. |
| Who are the fifteen? | Ids 101 to 115 for the whole run. Two guards walk at the armoury. South: 1 pehredar, 3 bandookchi at 0 s. South-east: 1 and 4 at 70 s. West: 1 bandookchi and 3 dhaava enter at 0 s, stand in the saddle while the flare burns, hide behind the ridge in the dark, and advance at 140 s. A man who falls early never comes back. |
| How do they enter? | At their own entry, only when it is 25 m or more from the soldier and out of his clear sight within 150 m. Otherwise the whole group waits, and after 10 s it tries another group's entry. N027 can take this over through `arrive`. |
| How do foes know where to go? | `Night.of(world).orders[foe]` names a goal. It says nothing about the soldier. `withOrders()`, which is part of `NIGHT_RULES`, runs calm men there. The order is also their post, so they go back to it when they have given up. A man with an order is never far for the director. Give an order only to a man as he enters: one who was far before still owes the director ticks, and would walk them all at once later. |

## What a caller must know

- **A retry turns `World.tick` back.** Key an event by run, tick and its place in the tick. A retry begins a new run log. From a checkpoint, first capture the save, then call `RunLogs.goOn(bytes, world)` with its bytes, and only then `recorder.forgetFingers(world)`. In any other order the log is refused, because it seems to begin in another start. From the very start it is `begin(world, attempt)`.
- **The retry point** is a copy taken after the tick on which the step changed. It lives in `Attempt`, never in the world. Every retry gets a fresh copy.
- **After 60 seconds the step is `defend`**, and the open spots stay usable. A late placement is not a step, so the retry point stays the start of `defend`. A filled spot stays filled after its device has fired.
- **Ticks.** If he arrives on tick T, the minute ends on tick T + 1800. A last placement on that tick gives one attack with both spots filled. The hold ends on tick P + 6300, where P is the tick the attack began.
- **A hold breaks** on a stick push of `Stick.WALK` or more (even into a wall), on movement, on release, on any hit, and on a fall in health. Crouching does not break it. A running hold keeps its id whatever drops nearby.
- **The radio** is taken by pressing the button within 2 m and letting go there. The comment above `playMission` in `Night.kt` says what counts as a press, a hold and letting go, for every button here. During the defence a press only records `ClueSeen`, once. It lies where the scout fell or was tied. If he ran away it lies where he began to run, and if he was shot on the run, where he fell. If he still stands, or has given up and is not tied, it lies where he is when the post is safe. The soldier can walk to every place on his way.
- **Entries.** An entry has a place for each of its men and a second row 2 m farther in, without the places that lie within 1 m of the first row. A group takes the free ones, comes whole or not at all, and is one squad of N025 from that tick on. A blocked group tries the other groups' entries after 10 s. The west group never does before 140 s. Nobody comes once the post is safe, and then there are no orders any more. The men of a group stand in a row, 0.9 m apart. Only two of each group stand at the hut and burn it. The others guard them 5 to 8 m from it and move up one by one when one of the two falls, gives up or runs away. Whoever gave up or runs away does the hut no harm.
- **After the post is safe** the men of the groups go back the way they came, by N026's `breakOff`. Whoever fights the soldier or has just lost sight of him (`Combat`, `Lost`) first ends that, and then he goes too. The guards of the post stay. `BrokeOff(men)` names those who turn back on a tick, and the first of them calls "Peeche hato!". It can come more than once. A man who runs away (`Foe.leaving`) gets no marker and no text, and the night never asks for him. The next step can be finished whether they are gone or not.
- **The hut** can lose health only from the start of the attack until the post is safe. A burnt hut ends the run with `HutBurnt` and without `Event.Lost`, because the soldier still stands. If both fall on one tick, the cause is the soldier's.
- **The flare** is a light of the world, `world.lit(at)`, for the 600 ticks after the attack begins. The soldier and the men see by it with the common rule. The fence falls at the end of its last tick and sends `Event.CoverBroken` like any other piece. `shownByFlare(world)` names the armed men of the west group in it who do not run away, for the map. It never names anyone else. It makes calm guards suspicious of their own place. They learn nothing about him.
- **The roof** can be left only by the stair. On it `soldier.raised` is 3 m and he can be seen and hit. In the room and outside it is 0. The rules know no floors, so a man in the room would see and hit him through the roof. No order leads there and nobody has followed him in, but a path through the door exists.
- **Ids.** Everything authored has its id reserved from the first tick, so nothing made later can take one.

**The heal hint** (N041) is a small part of its own, `HealHint`, with `HealHintCodec`. `nightWithDoor()` adds its rule, so `chowki7()` with `NIGHT_RULES` has none. The host reads `world.healHint`. It comes when he is below 60 health, has a bandage, has been behind cover with free hands for half a second and was not hit for 60 ticks. He sees it for 12 s in all, and a hit or a step out of cover only stops that clock. After at least 30 s of rest there is one more round of 12 s. It never comes again once he has begun to heal. A retry takes it back with the world.

## Home

M20's `FirstNight` beside N044 is what the campaign offers. `Attempt(..., slot = SaveSlot.PRACTICE)` plays the same night for nothing: it has no deeds, so izzat stays as it is, and its saves belong in `SaveSlot.folder`, apart from the campaign's.

## The view

- `button` is what `Uthao` sends as `Input.take` for as long as the finger stays down. Null hides it. The nearer thing wins, equal distances go to the lower id, and a running hold keeps its id. A spot is offered only while he carries a device.
- `target` is the marker, the nearest open spot (or the nearest device on the ground while he carries none), the trench, the radio, the foot of the stair and then the fire.
- **The trench.** When the attack has begun and he has nothing to place, the marker leads to the middle of `Step.Defend.trench`. It goes only when he has been anywhere in it, because the trench is the best advice in a fight too. After that there is no marker, or the one for a device that is still missing, because where he stands is his own choice. This is advice, and nothing waits for him there. A retry of the defence gives it again.
- `word` is the one line that tells him what to do now, and it is chosen together with `target`, so they never tell him two things. It is the text of the step. While he prepares without a device in his hands it is `NO_DEVICE`. During the defence it is `TRENCH` while the marker leads there, `OPEN_SPOT` or `NO_DEVICE` while a mark is still open, and `CLOCK_WAITS` when the clock stands at zero for that mark. N041's `lines()` puts the text on the screen. `HUT_THREAT` and `HUT_BURNS` warn him, as the next paragraph says.
- **The hut in danger.** `BurnersSent(men)` comes when men of a group set off to burn the hut, and `burners` names all who are sent there now and can still do it. When one is on his way and within 45 m of his place, `HutThreatened(men)` comes and `word` is `HUT_THREAT`. The first of `men` shouts. All of them are alive and on their way on that tick. The marker does not move for them, and while it leads to the trench the text stays with it. With the first harm `HutBurning(men)` comes, in the soldier's own voice. Then text and marker call him to the place where the first of them stands, and that wins over the trench and an open mark. `HutSafe` ends all this 5 s after the last man was near or did harm, or when the post is safe.
- `goals` has the lowest health of the night, whether he has pressed the button on the thing in the hidden crate, even with a full bag, and his kills with a bullet while the rules hold him in cover. A retry takes all three back with the world.

## A loss

On the tick the night is lost, call `world.lossReport(cameraHeading)` once and keep it. The loss screen shows N044's text, which says what to do next. Only where that has no advice, `word` says that he was out-shot or that the hut burned down. An attempt and a replay both add the loss record of N044 after the mission's rules. `withMission()` alone does not. `Attempt(..., hut = name)` puts the hut's name in the player's language on that screen, and the name is not part of the fingerprint.

## Counting

- A device never hurts a surrendered man and lets a man who runs away go, so it never costs izzat.
- `night.result()` is null until the night is won or lost. Its counts cover the whole sitting, with the parts he played again. Its goals are those of the last try.
- `night.deeds` is what `izzatAfter` needs. It is empty until the night is won, after a loss and in practice, so nothing is paid for a night that he may play again. Each man counts once for harm and once for tying, however often he retried. The host applies it once for each won night. `startOver()` carries no deeds, counts or retries over.
- `health` is what he has left on the tick the night ended, and 0 when he fell. The lowest health is in `goals`.
- A kill is silent when it was made with a blade or no living enemy stood within the noise.

A device kills through `applyHit`, so the rules send `Event.Kill` with the soldier's id and no weapon. `DeviceFired` only says that it went off. Never count both.

## Until other phases land

| Stand-in | Lives in | Replaced by |
|---|---|---|
| The cause of a death | `loss/Loss.kt` of N044. `Night` only adds what it alone knows, such as the burnt hut. | nothing |

## What Codex needs to provide

| Need | Why | Failing example |
|---|---|---|
| Terrain that answers `height` and `surface` for the ids and places in `Chowki7.kt`, within 1 cm | feet, eyes and bullets share one ground | a mesh stair that ends beside `STAIR_FOOT` leaves the soldier on the ground floor, so the fire never offers itself |
| The west fence section drawn from cover `WEST_FENCE` | it must vanish on the tick that opens the path | drawing it from a timer keeps a fence on screen that men walk through |
| Playing `Uthao` as a held button | one held finger places a device | sending `take` for a single tick never finishes a 60 tick hold |

## Golden

`:n039:goldenRecord` writes `native/firstnight/golden.txt` and `:n039:golden` compares it. Without the file the check is skipped. The night and its walk are in `n039/src/tools`.
