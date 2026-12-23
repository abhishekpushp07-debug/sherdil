# Claude fleet: one brief for twenty machines

Each machine owns the phases in its row and nothing else. The lead session judges every branch, merges it into `claude/sherdil-native` and writes the ledger.

| Machine | Phases | Branch | Own files |
|---|---|---|---|
| M01 | N006 | `claude/sherdil-n006` | rules: `Move.kt`, `Stamina.kt` |
| M02 | N007 | `claude/sherdil-n007` | rules: `Sight.kt`, `Cover.kt`, `Terrain.kt`, tools `Picture.kt` |
| M03 | N008 | `claude/sherdil-n008` | rules: `Aim.kt`, `Fire.kt`, tools `Range.kt` |
| M04 | N009 | `claude/sherdil-n009` | rules: `Hands.kt`, `Weapons.kt` |
| M05 | N010 | `claude/sherdil-n010` | rules: `Damage.kt`, `Armour.kt` |
| M06 | N011 | `claude/sherdil-n011` | rules: `Items.kt`, `Pack.kt` |
| M07 | N012 | `claude/sherdil-n012` | rules: `TakeCover.kt`, `Roll.kt` |
| M08 | N018 | `claude/sherdil-n018` | `native/actors/`, package `rig`, and the software renderer in `src/tools` |
| M09 | N019 | `claude/sherdil-n019` | `native/actors/`, package `walk` |
| M10 | N020 | `claude/sherdil-n020` | `native/actors/`, package `hold` |
| M11 | N021 | `claude/sherdil-n021` | `native/ai/n021/` |
| M12 | N022 | `claude/sherdil-n022` | `native/ai/n022/` |
| M13 | N023 | `claude/sherdil-n023` | `native/ai/n023/` |
| M14 | N024 | `claude/sherdil-n024` | `native/ai/n024/` |
| M15 | N025 | `claude/sherdil-n025` | `native/ai/n025/` |
| M16 | N026 | `claude/sherdil-n026` | `native/ai/n026/` |
| M17 | N027 | `claude/sherdil-n027` | `native/ai/n027/` |
| M18 | N034 | `claude/sherdil-n034` | `native/rules/save/`, `native/checkpoint-adapter/` |
| M19 | N039 N041 N043 | `claude/sherdil-n039` | `native/firstnight/n039/`, `n041/`, `n043/` |
| M20 | N044 N045 N046 | `claude/sherdil-n044` | `native/firstnight/n044/`, `n045/`, `n046/` |

## Start

```sh
mkdir -p ~/.gradle/init.d && cp native/rules/setup/mirror.gradle.kts ~/.gradle/init.d/
export LC_ALL=C.UTF-8
cd native/rules && ./gradlew test --tests '*StepTest'
```

Other builds use the same wrapper: `native/rules/gradlew -p native/ai :n021:test`. Read `native/rules/README.md`, your phase file in `guide/native/phases/`, and its linked `specs/Sxxx/tasks.md` one pocket at a time. The `src/core2` TypeScript is reference only.

## How the game fits together

- `Rules.BASE` holds the rules by stage. A module adds its own: `fun Rules.withSenses(): Rules = with(Stage.SENSES) { ... }`. Each AI phase starts from the one before it, so `Rules.BASE.withDirector()` is the whole game.
- A module keeps its state in one `Part` in `World.parts`, under its phase name. The part owns its copy and its digest. It never adds fields to rules classes. Events are its own `data class` types that implement `Event`.
- Rules phases may add fields to `Soldier`, `Foe`, `Input` or `Event`. Add the field, its copy line and its digest line. `StateGuardTest` names whatever is missing.
- x is east, y is south, heading is clockwise from north, all in metres, radians and 30 ticks a second. Use `StrictMath` for sine, cosine and arctangent, and draw only from `world.rng`. Nothing reads a clock or `Random`.
- **Enemies never cheat.** Only `n021` reads where the soldier is. Later phases ask it what a foe sees, last saw or heard. The fair-entry rule of the director is the one exception, because it protects the player.
- Publish your public signatures within your first few pockets, even when some bodies are `TODO`, and push. The next phase builds on them.

| Phase | Public surface the others rely on |
|---|---|
| N010 | `applyHit(world, hit)`: the only way anyone loses health |
| N012 | `Soldier.guard` (open, ducked or peeking), `insideArc(world, body, from)` for both sides, `startRoll(world, heading)` |
| N021 | `Senses.of(world)[foe]` with `aware`, `base`, `seesNow`, `lastSeen`, `heard`; `Rules.withSenses()` |
| N022 | `Minds.of(world)[foe]` with `state` and `pose`; `walkTo(world, foe, to, speed)`; `Rules.withMinds()` |
| N023 | grid, `findPath`, `coverSpots`, a foe's gun and burst; `Rules.withFighting()` |
| N024 | suppression, flank goals, grenades; `Rules.withPressure()` |
| N025 | `Squads.of(world)`, orders, shouts, radio calls, entry points; `Rules.withSquads()` |
| N026 | morale, surrender, tying, izzat; `Rules.withMorale()` |
| N027 | difficulty, intensity, near and far foes; `Rules.withDirector()` |

Agreed after the start, because the director (N027) sits above the other enemy phases and can only write to state that they own:

| Phase | Provides for N027 |
|---|---|
| N021 | `Senses.of(world)[foe].far`, writable, copied and in the digest. A far foe skips sight and still hears on the same tick. |
| N022 to N026 | Skip a foe whose `far` is true: no states, paths, guns or squad work. |
| N023 | `tuned(kind, difficulty)`: a foe's reaction and skill at this level. Damage is not in it. |
| N024 | `Pressure.of(world).hold`. While it is true, no new flank, push or grenade starts. Running ones finish. |
| N025 | A squad that is due waits in a list with the caller's position, its entry points and `optional`. It also says how many men it has. `arrive(world, squad, spots)` puts one man on each spot, chooses no place itself and takes the squad off the list. Only the director calls it, because each man's own spot must pass the fair-entry rule. |

Also agreed between the phases:

| Phase | Provides | For |
|---|---|---|
| N010 | `applyHit` refuses the soldier's bullets and blade on a foe with `surrendered` set. His blast does hurt that man, as N010.17 and rule 8 of IZZAT2 say, and N026 makes it cost izzat. | N026 |
| N023 | `coverScore(world, foe, threat, spot)`, public and pure. A writable `spot` for each foe, to which he runs and from which he fights. A writable `holds`: he keeps his spot, stays down 0.8 s between bursts and may fire blind at his last known place. | N025 |
| N024 | One event for each explosion with thrower, place, radius and the tick it left the hand. A blast hit can be told from a gunshot. | N026 |
| N026 | Works on far men too, because a squad can break anywhere. It moves a man who runs for an exit, so N027 leaves him alone. | N027 |

The clock asks for the player's input once for each tick that is really played: `GameClock.advance(nanos, { tick -> input })`.

When you need something that is not merged yet, first fetch its branch and merge it into yours. If it does not exist, write against the signature above with a small fake in your test, and note the pocket as waiting for a rerun.

## Decisions of the lead

These settle questions where a card was silent or two cards disagreed. Each one is a repaired card, so name it in your evidence.

1. **The soldier fires at a man who peeks.** `fireAt` asks whether his aim is good enough, so it is compared with the chance before the peeking half. The round itself still has half the chance. Without this, a standing man with an INSAS has 0.37 at 30 m against a threshold of 0.40 and never answers a foe who peeks. (N008, `Fire.kt`)
2. **Nobody shoots from a place where he cannot be shot.** A man who crouches or lies within 1.5 m of cover that hides him from his target may watch over it, but his chance to hit that target is 0 until he rises. It is one rule for both sides, in `targetFactor`: a direct shot needs a clear line in both directions. Blind fire has its own rule. (N008, `Aim.kt`)
3. **Difficulty numbers live in the rules**, beside `Difficulty`. `applyHit` in N010 multiplies damage to the soldier by `Difficulty.damage`, once. Everyone else passes plain weapon damage.
4. **Walking takes its route from above.** N022 moves in a straight line by default and takes a route function in `withMinds(...)`. N023 passes its path finder there.
5. `trigger` and `recover` in `Fire.kt` are public, so foes share the soldier's fire timing.
6. **Blind fire** happens in the lost state (N023.18) and also on a squad's order to cover a flanker (N025.12). Both aim only at the last known place, at 15 percent. A foe without that order keeps N023.18 as written.
7. **The soldier faces the man he aims at.** On a tick in which he has a target, is not sprinting, rolling, climbing or ducked, his heading points at that target. Otherwise it follows the stick as before. Walking sideways or backwards while he aims is then real movement, so his legs follow the change of position and not the heading. Flankers (N024) and the dark edge of the screen need his true front. (N008, `Fire.kt`)
8. **One rule for a fair entry, in the lowest module that needs it.** `Entry.kt` moves from N027 to N025 unchanged: 25 m or more away and unseen within 150 m, one open spot for each man, nearest to the caller. N025.16 and N025.22 prove it, and N027 calls it. `arrive` in N025 also emits the one event `Arrived(squad, at)`, which N026 and N027 read. Nobody else declares either.
9. **A route may avoid a front.** The search in N023 takes an optional `Avoid(at, heading)`: cells within 60 degrees of that heading and 25 m cost six times as much, and cells in sight of that place cost three times as much (S014.03). `avoid` is a writable field of the fighter, copied and fingerprinted. It holds the front the foe last saw, never the true one. N024 sets it.
10. **A far man hears a shout.** Far men do nothing by themselves, but a shout or a radio report tells them like anyone else, so the director can wake them (N027.15).
11. **One mark for a man who has left the fight.** `Mind.out` in N022 is writable, copied and fingerprinted. N026 sets it while a man runs for an exit. N022 to N025 skip him as they skip a man who surrendered, and N027 reads the same mark and leaves him alone.
12. **A far patrol walks the same path as a near one.** N022 gives `walkRoutine(world, foe, ticks)`, which moves a calm man several ticks in one call, with the same stops and turns. A man whom N022 skips has no velocity.
13. **`world.death` belongs to the current fall.** A man who comes back from 0 comes back through `revive`, which clears it. (N010)
14. **High ground beats low cover.** The rule that hard cover gives chance 0 from inside its arc holds against everyone except a shooter who stands 3 m or more higher and has a clear line to the man. N007 already looks over cover from there (S004.09), and one height must not mean two things. This narrows the acceptance line of N012.05.
15. **A scenario can carry what other modules author.** `Scenario` holds a list of setups, each with the name of its `Part` and a function that makes that part for a new world. `Scenario.world` runs them, so `run`, `InputLog.play`, `atLevel` and checkpoints all start from the same squads and missions without a special case. N025 adds it in `native/rules` and uses it for its `SquadPlan`.
    A setup also has `withMen(gone, copies)`, so a squad plan follows when the level removes or copies men.
16. **The shield man is the one exception to decision 2.** With his shield towards the soldier he cannot be hit from the front, but he can shoot past its edge. His flank and a blast are his weakness. (N008)
17. **One table of levels.** Reaction and skill stand beside `Difficulty.damage` in `native/rules`, with one `tuned(kind, difficulty)`. `numbers` and `eases` stay in N027, which alone reads them. Nobody types any of them again.
18. **A man can stand above the ground.** `Body.raised` is the height in metres of the roof or floor under his feet, 0 on the ground. Sight, bullets and the height rule add it to the ground's height. A mission sets it, saves and fingerprints keep it. (N007 adds it, N039 uses it)
19. **A light can last for a time.** The world holds timed lights with a place, a radius and the tick when they end. They count for the soldier's eyes and the foes' alike, through the same question that asks about lamps. (N007 adds it, N021 asks it, N039 fires the flare)
20. **A man who is `out` takes no part.** `Mind.out` ends his radio call, his job, his wind-up and his grenade, and nobody counts him, throws for him or plans around him. He still sees and hears, so he can run from the soldier. Each phase stops its own part for him. (N021 to N027)
21. **The leader has a neutral name on screen.** The table's id stays `sardar`, because the design owns it. No text that a player reads or hears uses that word: many read it as a religious name, and IZZAT2 allows enemies none. The screen says "Mukhiya" until the owner decides. (Every phase with words)
22. **A test stages one thing.** Since the men really fight, a test of one rule must keep the fight out of its way: the soldier out of sight, the men without guns, or the lowest `with…()` that shows the rule. One "Real" test for each phase plays the whole chain. Never loosen a check only because the men move now: first ask whether what they do is right.
23. **Settle from the bottom up.** While `claude/sherdil-next` has red enemy tests, N021, N022 and N023 push only repairs and new functions that change no behaviour. N024 repairs first, then N025, N026 and N027. Whoever changes how men behave runs all of `native/ai` and repairs every test it turns red, or sends the owner a patch.
24. **The range tool measures the gun, not the sight.** Its 27 rows keep their authored distances and lift the sight's limit through `fireWhen(world, fireAt, limit)`. In the game an iron sight still ends at 80 m. (N008.19, N009.23)
25. **A prisoner in the line holds his fire, as a civilian does.** He is never hurt either way, but the player must not see rounds go through him. A round that goes wide keeps clear of both. (N008)
26. **While he reloads he keeps facing the man he aimed at last,** until the reload ends or that man is gone. (N008)
27. **The automatic sidearm draws only at a man the pistol can reach.** (N009)
28. **A button is one press.** `reload`, `take`, `swap`, `roll` and the like are true for the one tick of the press, and the host sends it so. The rules do not guess whether a finger is still down. (N009, N015)
29. **A hit or a near miss from behind turns a man round.** It tells him the direction, not the place. Then he looks, and what he sees decides. Men who are shot one after another without a single round back are a fault, not a difficulty. (N021 tells, N022 turns, N023 fights)
30. **Duties, known facts and plans are setups.** Whatever an author gives the men before the first tick goes through `Scenario.setups`, so a log refuses another start. (N022, N025, N026)
31. **A log may begin at a checkpoint.** It then keeps the bytes of that record as its start. (N034 builds it after .29, N046 uses it)
32. **The dead stop the clock.** Once the soldier is dead the world stands still, so a long test of the men proves nothing after that tick. Keep him alive in such a test, or check that the last tick was reached. (Every phase)
33. **Men follow the orders of the night.** A calm man with an order goes to its goal. When he notices the soldier his own mind takes over, and when he has lost him for good he returns to the order. (N039, with `walkTo` of N022)
34. **N019 has two builders.** M01 builds .17 to .25 (stances, crawl, peeks, roll), M09 the walk and the end.
35. **Ducking saves him, it does not switch the enemy off.** A man who has finished more than half of his warning when the soldier disappears still fires the announced burst at the place where he saw him last. (N023, with its own blind round)
36. **A held action needs an unbroken finger.** Tying, planting, taking and bandaging count a tick only if the same button was down on the tick before. After loading it was not. (N026, N039)
37. **A tied man stays protected.** The world keeps the places of tied men, in its copy, fingerprint and save. The soldier's fire holds for them as for a prisoner. Only somebody in front of the gun counts, never one behind his back. (M03 builds it in N008 and N026)
38. **Foes act on what they know.** Every phase of `native/ai` runs `assertNoCheating(rules)`. The grenade goes to the place where a man saw him last, whether he is still there or not. The one exception: a prisoner stays while the soldier watches him, even if he does not know it, because that only helps the player. (N021 to N027)
39. **The hips follow the gun.** While he aims, Walker keeps the hips inside `AIM_RANGES` of N020 and crosses his feet or steps back instead. (N019)
40. **The pistol's reach counts his gait.** The automatic sidearm draws only when he could hit as he moves now. (N009)
41. **A muzzle flash is only a picture.** It gives nobody away in the first night. The groups come out of cover about 35 m away instead, because a rifleman sees 22.5 m in the dark. (N039)
42. **He shoots at a man he may shoot.** That means nobody protected is in the line and a steady aim reaches `fire_at`. Such a man comes before all others; a tapped man always stays the target. (N008)
43. **New owners.** M11 takes N041, M04 takes N043, M05 builds `native/watch`, a film tool that shows a real fight, M06 reviews `native/ai` as a whole and M02 `native/rules`.
44. **A dropped gun holds the rounds that were left in it**, at most one magazine, for the dead and for a man who gives up alike. `drops` on `FoeKind` says which gun a kind leaves behind. (M16 builds it in the rules, N073 reads it)
45. **Men behind cover stay down about 15 s after the last shot**, then they come out, not all in the same second. (N023)
46. **The bodies of the foes** are a gap in the plan: no pocket says how a man falls, aims, reloads or gives up. M02 builds `app.sherdil.actors.foe`, falls first.
47. **The phone may have Android 8.** `native/rules/gradlew -p native/android-api check` looks through everything that goes into the game for calls it does not know. Run it before you publish code that uses a new Java function.
48. **A burst that has begun is finished.** If he ducks after the first round, the others go to the place where he was seen last. This adds to 35 and replaces S013.17 in this one point. (N023)
49. **Men who are outranged leave the light.** Shot at from beyond their sight they take cover, prefer the darker of two equal places and never pause under a lamp while they are Alert. Only a gunner may spray towards a sound. (N023)
50. **Nobody walks through anybody.** `followPath` goes round another living person within about 0.7 m or waits for him. (N023 for everybody, N025 keeps squad mates 4 to 8 m apart)
51. **One small table says where a phase stands.** Every machine keeps `evidence/Claude/status/N0xx.csv` with 30 rows, `pocket,state,commit,waits_for`, and changes it in the same commit as the evidence. The states are proved, built, waits and open; `fleet/status.py` says what they mean, checks the table and compiles all of them. A pocket is only proved when somebody who did not write it broke its check and accepted it.
52. **The dark counts for his gun as well.** The light and weather factor of `design2/senses.json` applies to the sight on his gun: iron sight 80 m by day, 40 m at an unlit man at night, full range at a man beside a lamp or under a flare. He still sees them, only the gun waits and says why. Before, 160 nights passed without one enemy round, because a rifleman sees 22.5 m in the dark and he shot to 80 m. (N008)
53. **The groups of the first night are squads** with a `SquadPlan`, so they cover each other and can give up. (N039)
54. **One entry for the whole first night.** `app.sherdil.firstnight.FirstNight` in `n044` holds the mission, the rules of every phase, the codecs and the start of an attempt. Pilots, replays, benches, the film tool and the app play exactly that, so nobody can forget one half of a rule. The armoury door (N041.12) is on. (N044)
55. **Withdrawn: the camera does not count for a fair entry.** A man the soldier cannot see is never drawn (N029.21), so the camera shows nothing he should not know.
56. **Open: does his muzzle flash give away the place?** Decision 41 was made when his gun reached 80 m at night. M05 tries it at 40 m: a shot without a suppressor is a light on him for that moment, and whoever looks that way learns the place and nothing more. It comes only if the nights show that careless players then lose and careful ones win.
57. **One revision number for all rules**, `FirstNight.REVISION`. It stays 1 until the first release. After that it goes up when a saved run would play on differently. Older saves still open, run logs of another number are refused. (N044, N034)
58. **A gunshot is heard from where the round starts**, at the muzzle and not 0.3 m above the ground. A foe with a clear line to the muzzle knows the place exactly, also over a sandbag. (N021, N008)
59. **A man who is shot at stops walking**, also before he has seen the shooter. He runs from cover to cover towards the place he heard, 2 to 4 s at a time, while others stay down or fire. Without cover he goes back out of the light. Measured before: none of 259 men got from 40 m to 22 m alive. (N023, N022)
60. **A flanker who gets the line job stops running round.** N024 puts the flag on the fighter and obeys it, N025 writes it.
61. **A gun that settles keeps its man.** Nobody who only comes first in the order takes the target while the gun is still settling on a man he may shoot. A tap, a death, hands up, hiding, or a man very near change it at once. (N008)
62. **When the post is safe, attackers who are not fighting break off and leave.** Those in a fight go on. (N039)
63. **The first duck protects at once**, though his body needs four ticks: doubt goes to the player. Coming back from a peek he waits the five ticks, and from the tick he goes down he starts no new shot. (N012)
64. **He can heal himself.** The first night gives him two bandages, but no pocket built the rule. Input `heal`, a press: the smallest item that still helps, with the numbers of `design2/gear.json`. It is spent at the start and health rises evenly. His gun stays silent meanwhile, he walks at most; behind cover it goes on. As the scorecard asks, being hit breaks it off, and so do sprint, roll, climb, swap, take, tie and a shot he asks for (tap, blind fire). What he has gained stays. (native/rules, built by N034's machine)
65. **A man who runs away is no target.** His own aim leaves him out, like a man who has given up, and a tap cannot mark him. A round in the air or a blast can still hit him. The mark is `leaving` on `Foe`. (N026 sets it, N008 reads it)
66. **A stair is walked, not jumped.** On it his height grows evenly with the way he has gone; sight, sound and rounds use the real height. On Chowki 7 it runs straight along the east wall of the hut, 18 treads of 0.30 m. (rule N012, map N039, legs N019)
67. **Izzat of a mission counts for its first won night only**, like the completion credit. A lost or restarted night did not happen. (N044, N034)
68. **A man may flank, rush and throw at the newest place he knows**, seen by himself or heard exactly by a shot, not by footsteps. The grenade keeps its 6 s, its warning and its way out. Measured before: three players who stay in one place of the trench never died on any level, and nobody flanked them or threw a grenade. (N024)
69. **A flanker breaks off when he is hit or rounds pass close**, not because the soldier's gun turns towards him. (N024)
70. **A roll with the stick still held runs on.** Nobody is caught by cover he runs from; without the stick a roll that ends beside cover ends ducked. (N012.20)
71. **An empty gun without rounds gives way to the pistol, also later**, as soon as a man he may shoot is in the pistol's reach, and not only in the tick of the last shot. With reserve left the older rule stays. (N009)
72. **A round that goes wide wears the breakable cover it strikes**, like one that hits. (N010, N008)
73. **The first night teaches healing once.** The first time he is below 60 health, has a bandage, stands behind cover and was not hit for 2 seconds, the heal button pulses with one line. It ends when he heals, leaves cover or is hit, and comes back at most once more. It pulses for at most 12 seconds and rests for at least 30. (M11 in N041's build, text with M19, rule of decision 64)
74. **Each of his rounds pushes the camera** 0.15 to 0.2 degrees up and back in 3 to 4 ticks. It never moves the aim, never adds up in a burst and can be switched off. (Codex, N029; tried first in the film camera of M05)
75. **After a reload from an empty magazine he pulls the bolt**, inside the time the reload has today. Pictures only. (M10)
76. **Height follows a change of stance over its ticks** in the rules, for him and for the men, instead of jumping at one end. A man who changes his stance moves at the slower speed of the two meanwhile, as the player already does; before, his drawn body stayed up to 3 m behind him. One change with one new golden. (M07 with M01 and M03)
77. **Only a won night writes izzat, in both directions.** A lost or practice night writes nothing, because he plays the same night again; the loss screen still shows the counts and the grade. This settles "won or lost" on the card of N039.19. (M19)
78. **A man who has begun a run to cover finishes it**, also when he comes within his own sight of the soldier. Before, he dropped it in the open and walked on under fire. It makes the fight harder; that is balanced by how many men fight at once and by the pace of the waves, never by worse men. For the simple test player the goal over at least 120 seeds is: Rangroot 70 % and more, Jawan about half, Commando a quarter, Sherdil a tenth. (M13, balance M17 and M19)
79. **On the stair everybody walks at most 1.5 m/s**, up and down. At the 2.2 m/s of a walk he would take seven steps a second on treads of 0.30 m. (M07, M09)
80. **Men who fight him fire in turns.** Their warnings are drawn together within about 0.8 s, each man with his own small delay, and after the volley nobody begins a new warning for a gap of about 3.0, 2.5, 2.0 and 1.5 s from Rangroot to Sherdil. Whoever has fired stays up over his cover for about 2 s and watches, and a hit or a near round sends him down at once: that is the player's reward for ducking, because without it there is nobody to shoot in the gap. Others begin their bound with the volley, while he has his head down, and are behind something when the gap begins, because the gap is his time (measured before by M05: not one of about 60 flanks a player reached his side). A man under about 8 m does not wait, a grenade keeps its own warning, and every warning keeps its length. Measured before (M17, 100 fights each, sandbags): ducking at every warning wins 8, 4, 1, 0, ducking only to reload 91, 58, 15, 3, because six men warned one after another and he was down three quarters of the time. **Not built.** The player who lost everything ducked at every warning on the map, in 0.25 s. One who heeds only men he sees, with a person's reaction, wins 91, 58, 23, 2 of 100 against 90, 57, 14, 3 for ducking only to reload. The finished patch stays on M14's branch in case 82 is not enough. The bounds of the flankers are built without the turns.
81. **The two men who come to burn the hut go on after a short look**, whatever noise they hear on the way. Before, the hut was in danger in 3 of 397 held nights. He must see and hear them come. (M19)
82. **The warning before a shot lasts 1.1, 0.8, 0.65 and 0.6 s** from Rangroot to Sherdil, not 0.5 s for all. Measured before (M16, squads broken of 120): 111 with a reaction of 0.3 s, 45 with 0.4 s, 2 with 0.6 s, because the way down takes 0.17 s of the warning. A person on a phone needs about half a second, and scorecard F4.1 asks for 0.6 s and more. Every test player who obeys warnings reacts after 0.35 to 0.7 s, drawn anew each time. (M13)
83. **No night without an end.** At zero with an open mark the clock waits while an attacker is left who has not run or given up. When none is left, the post counts as held, with or without the device. At zero one line and a call on the radio say what is missing. Before, ten of ten nights of a beginner who laid only one device never ended. (M19)
84. **A suppressed shot alarms a man within half of the metres it carries** (pistol 5.6, SMG 6.9, DMR 11.3) and makes him suspicious beyond. The exact place he heard always wins over a place he only guesses. (M11)
85. **From prone, Aad protects at once and the body still takes its time.** He cannot peek or shoot over the cover before the 18 ticks of getting up are over. Before, one tap had him standing after 7. (M07, M01)
86. **The warning mark is shown only for a man whom the soldier sees,** in the picture or at its edge. A man behind a wall, or one who fires blind, gets only his sound. (Codex draws it; test players heed the same.)
87. **Whoever comes up somewhere else is a surprise again.** If the soldier rises more than about 3 m from the place a man knows, that man needs his reaction time again before he may warn. (M13, measured by M14) **Waits:** M14 measured that it helps only behind one long wall by day. First 82 is measured alone, because a longer warning may do this job too. Patch and test are kept.
88. **M16 has finished N026 and takes over N046** (Combat replay integrity) from M07, and goes on pushing to `claude/sherdil-n026`.
89. **For a man whom a civilian hides, the soldier waits half a second,** or the time his gun needs to settle when that is longer (DMR 0.75, .338 1.6, LMG 0.6 s). A man he no longer sees he leaves at once. Not built yet. (M03)
90. **A tap does not bind blind fire.** Ducked, he takes the marked man first and another when the marked one is out of reach or covered by a civilian. Not joined yet. (M03)
91. **After zero the men who are left go for the hut.** 83 still leaves nights without an end when the last attacker never comes, for example while the player stays ducked in the trench. This keeps the danger, a fixed time would not. Not built yet. (M19)

## From stand-ins to one real enemy

A phase that is proved only on stand-ins has proved nothing about the game. So the enemy phases now connect from the bottom up, and each one does it as soon as the one below it has:

1. `Rules.withMinds()`, `withFighting()`, `withPressure()`, `withSquads()`, `withMorale()` and `withDirector()` take no arguments, and each contains the one below it. `Rules.BASE.withDirector()` is the whole enemy.
2. No interface in main sources stands in for a phase below. The code calls that phase directly. Fakes live in tests only, and only where a case cannot be set up for real.
3. Each phase has one test named "Real · …" that starts from a plain `Scenario`, sets nothing by hand, steps `Rules.BASE.with…()` and sees its behaviour happen: a man on patrol notices the soldier and goes for him (N022), takes cover and hits him (N023), pins him and comes from the side (N024), calls his squad (N025), loses his nerve (N026), and the director brings help from a fair place (N027).
4. The pockets proved on stand-ins are run again on the real connection. Until then their evidence row says "stand-in".

## Two joint branches

- `claude/sherdil-native` is always green: every build passes there. Start from it and merge it every ten pockets.
- `claude/sherdil-next` holds the newest work of all machines, merged by the lead, and may fail. When the lead names a failure of yours there, merge `origin/claude/sherdil-next` into your branch, repair it there and push your own branch. Only the lead pushes to either.
- **Merge `origin/claude/sherdil-next` before every push**, so that you meet other people's changes while they are small. Resolve the conflicts there: keep both sides' behaviour, and ask only when they truly disagree.
- **Who changes a shared rule repairs what it breaks.** After a change in `native/rules`, or in a phase that others build on, run the tests of `native/rules`, `native/actors`, `native/ai` and `native/firstnight` once (add `--continue`) on that merge. When a test of another phase fails only because your rule is now more correct, change that test in the same commit and say so in your evidence. When it fails because your rule is wrong, repair your rule.
- A new field of `Input`, `Options`, `Gun`, `Soldier` or `Foe` needs an example in `ReplayTest`, `StateGuardTest`, `MoveEdgeTest` and the random pilot. Those tests tell you where.

## One pocket at a time

1. Three agents work on each machine: a **builder**, a **breaker** and a **reviewer**. The builder writes the failing test, sees it fail for the right reason, then writes the least code that passes. The breaker writes the adverse case and breaks the production code to see the proof fail. The reviewer reads the diff cold, against the acceptance line, and reruns the check. While one pocket is in review, the builder starts the next.
2. Run only the check that the pocket names. Run the whole module once every five pockets, and before a push.
3. Commit as `N021.07: Fill awareness while in view`. Push after every pocket or two. Every ten pockets run `git fetch origin claude/sherdil-native && git merge --no-edit FETCH_HEAD`.
4. Keep one file, `guide/native/evidence/Claude/<phase>.md`, with one table row for each pocket: ID, commit, command and real result, the break you made and what caught it, reviewer verdict. Say plainly when a pocket waits for a phone, a person, Filament on a device, or another phase. Never write to `guide/native/ledger/`.
5. After three failed tries write down the failure and move to the next pocket that does not depend on it. When nothing in your phases can move, improve the weakest proof you have, then finish.
6. A wrong card is repaired, not guessed around. Log the ID, the reason and the new check in your evidence file. Never change a number in `design2/` to make a check pass.

## Quality

- The least code that fully solves the pocket. Plain names. Few branches. No unused options, no speculative interfaces, no classes that only forward. Comments say why in a sentence of ordinary English.
- A test name says what a player or a developer would notice. A test must fail when the behaviour is missing, broken or late.
- The phone costs ₹15,000 and its processor is several times slower than this machine. The rules, the senses and the enemies together get 4 ms at p99 here in the crowd, and less is better. Do not allocate in inner loops without need.
- Follow `docs/v2/IZZAT2.md`: no real place, person, unit, religion or country. Our soldier is never shown bleeding. The soldier's bullets and blade never hurt a man who surrendered, and nothing of his ever hurts a civilian. A blast on a prisoner is possible and costs izzat.
- Pictures for inspection come from plain Kotlin on the JVM and go to `build/`. Look at them yourself. Commit one only when a reviewer needs it, under 300 KB, in `guide/native/evidence/Claude/`.
- Do not commit `native/rules/golden.txt`. When a rule changes on purpose, say so in the evidence, and the lead records it again after the merge.
- Do not reformat or rename what another machine owns. Ask the lead through your evidence file, under **Requests**, with a failing example.
- Push only to your own branch. No pull requests, no force pushes, no changes to `main`, `sherdil-2`, `claude/sherdil-native` or any `codex/` branch. Never ask for or store keys or personal details.
- N051 and later stay closed until the owner has played N050 and said yes.
