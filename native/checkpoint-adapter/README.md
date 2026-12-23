# What the host must do

This module keeps two things in one private folder: the checkpoint of a run, and the player's profile. It cannot see the
game around it, so these rules are the host's.

## The folder

- `DiskFiles` needs a function that syncs a folder, because Java alone has none. On Android open the folder, call `fsync` on it
  and close it. Throw an `IOException` when that fails. Without it a power cut may undo a save that was reported as done.
- `DiskFiles` makes the folder and syncs the one above it, which must exist already.
- Make one `CheckpointStore` for the folder, as with `ProfileStore`. Two of them would move each other's files.

## Paying results

- Totals always come from `profile.claimed`, worked out again whenever they are needed. Never add up what a call answered or threw.
  Then a game that ends at a bad moment loses nothing and pays nothing twice.
- What a call answers with is news: show each result once. A host that stores payments somewhere else pays exactly these, and follows
  the rest of this list.
- Make one `ProfileStore` for the folder and keep it. Two stores do not wait for each other.
- `chooseLanguage`, `chooseLevel`, `begin`, `resume`, `claim` and `win` each answer with the results to pay now. **Pay whatever any of them
  returns**, always in
  the same place, and store the payment at once. Even the choice of a language may return a result, when an earlier try had failed half way.
- When a call throws, nothing is to be paid yet. Keep the result, and ask `claim` again for the same one until it answers.
  It may have reached no file at all, and then no other call can return it.
- A result is never paid twice. In two rare cases it is never paid:
  - One file is lost while only the other one had the new result, or the disk fails right after both have it.
  - The game ends after the answer and before the host has stored the payment.
- A phone backup must hold both profile files or neither of them. One old file beside a new one looks like a save that
  stopped half way, and that pays again. Payments that you store
  somewhere else belong in the same backup.
- For a practice night call neither `ProfileStore.begin` nor `win`. Only a won real night changes the izzat, the rewards and
  the best wins. The store cannot tell the two apart, and `win` keeps a best win even for an attempt that never began.
- Every start of a mission is an attempt of its own, because the profile keeps which attempts are won.
- After a won night make this one call: `win(attempt, scenario, best) { izzat -> ... }`. One write keeps the reward for completing the
  mission, its izzat, the better win, and that this attempt is over. Only the first won night of a mission is paid and changes the izzat.
  The store decides that, so do not ask the profile yourself. `Won.counted` says whether this night is the one, and `Won.later`
  whether another night was. When both are false, the profile was lost and does not know this night. The answers stay the same when you
  ask again or after a new start. Lost nights and nights that he leaves need no call.
- Call it when the result screen appears, and not on the tick in which he wins. It also marks the night as over. A game that is closed
  during the ending then still offers the night from its last checkpoint, and he sees the ending after all.
- If `win` throws, call it again until it answers. If he leaves before that, the night is still on offer, so he can win it again.
  On Sherdil there is no save, so there that night is lost.
- Use `claim` only for a result that he gets while the mission goes on. Do not call `win` after a death or when he leaves, because
  the same attempt goes on from its checkpoint.

## Attempts

- Every new attempt gets a random 64-bit number. Never count on from the profile, because the profile can be lost and would
  then give an old number again.
- Call `ProfileStore.begin(attempt)` once, before the first tick. If it throws, try again before the run starts. Without it the attempt
  is never paid.
- When `ProfileStore.begin` keeps failing, do not stop him from playing. Show `NIGHT_NOT_SAVED`, and give no capture of it to the
  worker. Never call `ProfileStore.begin` for it once a tick was played: nobody can tell then what it was paid.
- Do not call `ProfileStore.begin` when a run is resumed. After a lost profile that would pay its results again. Call
  `resume(attempt)`, which makes that run the one that began last. If it throws, let him go on. He is then only asked once more the next time.

## Saving and going on

- Save only through `StepSaves`, in the clock's `onTick`. It knows which modes and levels have checkpoints.
- Give each capture to one `SaveWorker`, which writes away from the play thread. Before you open a save or use the store in
  any other way, close the worker. Otherwise a save that still waits may land afterwards.
- While the mission loads, play one tick on a `world.copy()`, make one capture of that copy and throw both away. The first capture
  of a process is far slower than the others, because Java still has to load the code. At tick 0 a capture is refused before
  any of that work, so it needs the tick.
- Open a save behind the loading screen and not on the play thread. The grid in which the enemies look for their ways is built then.
- Give `afterTick` and `afterRetry` what the player did in this attempt that is not in the world, such as how often he tried again
  and what the result screen counts. Its owner writes a `PartCodec` for it, which `Records` gets as `sittings`. `Found.Game.sitting`
  gives it back.
- Make one `StepSaves` for each run that starts: `StepSaves(records, mode, attempt, step)` for a new attempt, with the step it begins
  with, and `StepSaves(records, mode, found.header)` for a save that the player goes on with. The opened save then counts as this
  run's checkpoint.
- Keep a `world.copy()` of the checkpoint in memory, with its step: of `found.world` before `forgetFingers()`, and of the world at every
  tick for which `afterTick` answered with a capture. When he tries again, go on from a copy of it, and before `forgetFingers()` call
  `afterRetry(checkpoint, step, sitting)`. Offer the capture. Then ending the game does not undo a loss. Null means only that
  nothing was saved, as in a practice night, on Sherdil, or before the first checkpoint. It does not say that the mission begins again.
  Where he goes on is for the mission to decide, with `Attempt.retry()`. Only without a copy in memory does the night begin again,
  and never from the save on the disk, which may be of another run.
- A retry turns the tick back, so it begins a new run log: `goOn(records.write(capture), world)` with the capture and the world he goes
  on from, then `forgetFingers` of the recorder.
- A mission that begins again after a loss without a checkpoint is a new attempt: a new number, `ProfileStore.begin`, a new
  `StepSaves` and `RunLogs.begin`.
  What he did after the last save is still lost when the game ends before he tries again.
- While a run is logged, call the `forgetFingers` of its `Recorder` and never the world's, or the log plays differently.
  A log whose input changes at every tick reaches the 4 MB of `Records.MAX_BYTES` after 75,000 to 107,000 ticks. So begin a new log
  at each checkpoint.
- After a failed save you may offer the same capture again to the same worker. There it never pushes out a newer one. Wait a few
  seconds first, because a full disk stays full. What `onSaved` throws comes out of
  `close()`.
- Make the store as `CheckpointStore(files, records, profiles::open)`. Then a won mission is not offered, the run before it that he
  did not finish is, and saving pushes no unfinished run out for a won one. A run that he left before its first save does not
  bring the run before it back as if it were the latest: that one is `ANOTHER_RUN`.
- Before a run starts, ask `offer(difficulty)` what the player can go on with. When `Found.Game.from` is `ANOTHER_RUN`, call
  it an older save, and never open it without asking him. Only one older run has a place.
  Show `header.difficulty` beside every offer, because a run keeps its level when he has chosen another one since.
  When a player goes from run B back to run A, the first new step of A puts B's save there, and the older save of A is gone.
- When the player goes on, after opening a game or after coming back from another app, call `world.forgetFingers()` once before
  the first tick. Do the same for a new run, at tick 0. Take the controls of every tick from its answer with `fingers.input(touch)`, until he leaves again. He
  stays hidden if he hid, and holds his fire if he was told to.
- Put into `touch` only fingers that came down on a game control after that. Keep a set of the pointer ids whose DOWN landed on
  a game control after `forgetFingers()`, and empty it at every such call. Ignore every other pointer until it is lifted
  and comes down again. A finger that lifts from the button that goes on, or that moves the camera, leaves `touch` as
  `Input()`.
- The hold-fire button shows and sets `fingers.holdFire`. What `touch` says about hold fire is ignored.
- Opening never changes a file. `Found` says what there is, and only the player decides about saves that cannot be opened.
- Saves survive a game update that changes a table. What he holds comes down to what today's tables allow: rounds, armour and
  stacks above the new limit, a gun mode that is gone, and a reload into a gun that is full now. Things that the game no longer
  knows leave the bag. A changed map does not open.
- Give each `Place` a `content` number that changes whenever anything of the mission that is not in its `Scenario` changes. A slope is
  code too: the map's number knows the zones but not their terrain, so change `content` when you change one. Older
  saves of it then do not open. `Found.Unusable.changed` names the run, so offer to begin the same mission again.
  When an earlier run opens in its place, `Found.Game.changed` names it, so show `MISSION_CHANGED` as well.
- When `Found` is `Unusable`, show its `notice`, and for `TooNew` show `SAVE_TOO_NEW`. Ask the player what to do. `CouldNotRead` may pass,
  so try again first and show its `notice`. When it lasts and names files in `silent`, ask him too.
- Ask him also during a run, when the game he plays opened well and no save succeeds. That is `BlockedByNewer`, or a `Failed`
  that keeps naming files in `silent`. The save he plays from stays, unless its own file is one of those in `silent`. Then
  that one is moved aside too. So offer the newest capture again to the new worker straight after `clearTheWay`.
- Call `clearTheWay()` only when he has chosen. After `CouldNotRead` or `Failed` pass the `silent` that he was asked about. It
  moves the files that are in the way aside and deletes none. If it fails and names other files, nothing was moved, so ask
  about those. After it is done, `offer(difficulty)` finds the save before them, if there is one. He may go on from it or
  begin again, and saving works.
- Close the `SaveWorker` before you call it, and make a new one afterwards.

## Messages

- When a save fails, also with `BlockedByNewer`, show `notice.text(language)` once, with the language of the profile, and let him play on. The newest
  save from before is still whole. The reason beside the notice is for developers and is never shown.
- When the game starts, ask `ProfileStore.notice()` before anything is written, and show what it answers. A newer game's profile is
  kept aside by the first write.
- When a call of `ProfileStore` throws, show the notice that `noticeOf(problem)` answers. It knows by itself whether a file did not
  answer or saving failed.
- When `ProfileStore.open()` throws, try again first. When it lasts, or when `ProfileStore.begin` keeps
  failing although there is room, ask him whether to go on without the file that does not answer, and only then call
  `ProfileStore.clearTheWay()`. While `open()` throws, that loses his rewards and settings, so say it. When `open()` answers, it loses
  nothing.
