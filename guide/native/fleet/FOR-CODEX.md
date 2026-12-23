# What the Android host needs to know

Collected by the Claude lead from all machines. Every line comes from a test, a measurement or a film of the joint code. `native/watch` draws a real fight on a desktop and is the shortest way to see all of it.

## The loop

- `GameClock.advance` asks for one input for each tick it plays. Hand out one queued tap for each tick, never the same tap twice.
- Read the events of a tick inside `onTick`. The next tick clears them, so a host that reads once for each frame loses shots.
- A button is one press. The host sends it for one tick. Held actions (tying, lighting the fire, first aid) need an unbroken finger.
- A finger that was down before a retry or a loaded save does not count. `World.forgetFingers()` returns `Fingers`; give it `Input()` until that finger was lifted.
- `DiskFiles` needs a function that syncs the folder, or a power cut can lose the newest save.

## What the player must be able to read (N029, N032)

- A man 20 to 30 m away is about 45 pixels high in the player's view of N029.01 on a 720 pixel screen. A warning that only his body shows is lost there. The warning needs its own sign at the man.
- **The edge marker of N032.13 decides whether a fight is fair.** In 179 of 238 runs with a hit from the side, no other warning came first. It must appear the moment a man off screen starts to aim and the soldier has him in sight (`foe.id in world.visible`), with a sound from that side. **A man out of his sight, behind a wall or firing blind, gets the sound and no mark** (decision 86): a player who ducked at every warning on the map won 34 of 100 fights on Jawan, one who heeded only men he sees won 58. A mark once shown stays until the act happens or is taken back, also while the soldier is ducked.
- The data for that marker is there. `Tell(who, act, at, seconds)` comes for every warning, on screen or not: start the sound from it. `Minds.of(world)[foe].pending` is `Pending(act, ticksLeft)?` and survives a save: draw the mark while it is there and the man is hostile, at his present place and not at `Tell.at`. `Acted` says that the act happens; a mark that ends without it was taken back.
- **A man the soldier cannot see must never be drawn (N029.21).** Fair entries depend on it: from the camera's height 52 % of the places where men enter random maps would be visible.
- `soldier.holding` says why his gun is silent: a civilian or a prisoner in the line, and soon darkness. Without a sign for it the silence looks like a fault.
- **He must be told once that he can bandage himself.** `World.healHint` is a `Word` or null, on every tick. While it is there the heal button pulses and the word stands beside it in the player's language ("Patti baandho. Aad mein raho."). The host adds no timer: the night decides when it comes and goes, and a save keeps it. The button sends `Input.heal` for one tick.
- When help is called, `HelpCall.eta` gives the seconds until it comes.

## A full bag (N011.25)

Without this the player only reads that there is no room, and never that a mission item would fit after an exchange.

- `offeredItem(world)` names the thing for the take button. `Input(take = item.id)` takes it. What fits is taken, and the rest stays on the ground.
- When nothing fits, the event `PackRefused(itemId, reason)` comes. `refusalText(reason)` says why, and `itemName(itemId)` gives the name, both in three languages.
- On `Refusal.HEAVY` ask `roomFor(world.soldier, itemId, count)`. It changes nothing and never names a mission item. The count is 1, or 2 for the claymores of a mission.
  - An empty list: it fits now. Take it.
  - One `DropPack(itemId, count)`: offer the exchange, "put down 2 medkits, take the radio". When the player agrees, send **one** input with both: `Input(dropPack = drop, take = item.id)`. Rounds underfoot fill any room that is free for even one tick.
  - More than one: send only the first, then `Input()` for one tick, and ask again.
  - Null: no exchange helps. Say so, and point to a bigger pack.
- On `Refusal.LIMIT` offer nothing. He already carries as many rounds of that calibre as he may.
- The first press must be over before the exchange: one tick with neither `take` nor `dropPack`. Ask again if he has moved or anything changed while he was reading. The fight goes on meanwhile.
- `PackTest` plays this example from the refusal to the exchange.

## Small things the host calls or draws

- **Warning mark.** `Minds.of(world)[foe].pending` is `Pending(act, ticksLeft)?`, null when no warning runs, and it is saved. Draw the mark while `foe.hostile && pending != null`, from the first tick on which `foe.id in world.visible` too.
- **Camera push (decision 74).** 0.15 to 0.2 degrees up for each of the soldier's rounds, back in 3 to 4 ticks. It never moves the aim, never adds up in a burst and can be switched off. The numbers of `native/watch` (never more than 0.18 degrees, back 4 ticks after the last shot) pass our judge, who hardly feels them in pictures. If it is too weak on a phone, make it larger and keep the 4 ticks.
- **After a won night (N034).** Call `ProfileStore.win` once, when the result screen appears, and again if it throws. Call `ProfileStore.begin` only for a new attempt and `ProfileStore.resume` when he goes on with a save. Show totals from `profile.claimed`.
- **Save, resume, retry.** The order of the calls stands in the last section of `guide/native/evidence/Claude/N044.md`.

## Bodies and pictures (N028, N030)

- `Walker` (legs), `Recent` and `hold` (arms and gun) and `FoeBody` (foes) take the finished world once after each tick, and a fraction for each frame between two ticks.
- For the soldier the order matters: first `recent.observe(world)`, then `walker.observe(world, recent)`. Without `recent` his hips do not follow his aim, and his hand leaves the gun more than twice as often.
- Calm men hold poses such as WARM, LIE, TALK and WORK for minutes. `FoeBody` gives them small idle movements; a renderer that freezes far men must not freeze the near ones.
- The clothes of the intruders are a dull grey-brown. A first version came out orange and could be read as a religious colour.

- Ground (N014, N036): a ledge of 0.5 m without a ramp never looks natural when a man walks over it. Slopes of at most 0.5, or steps of at most 0.2 m. Stairs: treads at least 0.30 m deep, about 0.17 m high.
- Camera (N029.01): 10.1 m behind him a man at 18 m is 51 of 720 pixels high; at 7.5 m he would be 56 and a quarter of the overview is lost. The pictures are in `evidence/Claude/WATCH-camera.jpg`. Our advice is to keep the camera.

## Build

- Rules, enemies, mission and bodies are plain JVM modules: Gradle 8.9, Kotlin 2.1.21, JVM 17, the same as `native/`. Use them with `includeBuild`.
- `native/rules/gradlew -p native/android-api check` proves that nothing in them calls a Java function that Android 8 lacks.
- Speed on a desktop, processor time p99: rules with 200 men 0.2 ms, the whole enemy with 200 men 1.2 ms. No phone has measured it yet.
