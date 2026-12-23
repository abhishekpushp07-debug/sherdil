# N023 cover and counterfire: shared design

Read first: guide/native/fleet/README.md, guide/native/phases/N023.md, specs/S013/tasks.md (behaviour and numbers; its TS paths are reference only), docs/v2/IZZAT2.md, and native/rules/src/main/kotlin/app/sherdil/rules/*.kt.

## Places
- Builder: /home/user/sherdil, branch claude/sherdil-n023. Only the builder commits there. Only the lead (main) pushes.
- Breaker: worktree /tmp/claude-0/s/987906204020/scratchpad/breaker. Reviewer: worktree .../scratchpad/reviewer. Both detached: `git checkout --detach claude/sherdil-n023` to see new commits. They never commit, and never touch the builder's checkout.
- Code: native/ai/n023/src/{main,test,tools}/kotlin/app/sherdil/ai/fight/. Do not edit native/rules or other phases. A need there becomes a request with a failing example in guide/native/evidence/Claude/N023.md.
- Tests: `export LC_ALL=C.UTF-8; native/rules/gradlew -p native/ai :n023:test --tests '*NavTest'`. Mirror init script is installed. 4 cores are shared by three agents. Run one gradle at a time each, and let gradle run several test classes at once with maxParallelForks = 2. Keep measuring scripts near a minute, unless a reliable answer needs longer. Never drop a check or a seed to go faster.

## Seam to N021 and N022 (neither exists yet)
`class Known(val stance: Fight, val seesNow: Boolean, val lastKnown: Vec2?)` with `enum Fight { CALM, COMBAT, LOST }`, and `fun interface Knows { fun of(world: World, foe: Foe): Known }`.
`fun Rules.withFighting(knows: Knows): Rules` now. `Rules.withFighting()` = withMinds() + the real binding, when N022 is merged. Only the test fakes may read the live soldier position to decide what a foe knows. Fight code reads lastKnown for every choice. The one exception is the moment of firing with seesNow, where hitChance and shootAt need the soldier's body.

## Public names (publish early)
- `class Grid`, `gridOf(world)`: 1 m cells, closed where a body of BODY_RADIUS centred in the cell overlaps cover. Rebuild when a cover piece comes or goes. Derived data: not digested, never able to change results after a copy.
- `findPath(grid, from, to): Path?`: 8 neighbours, octile, no corner cutting, ties by cell index, straight runs dropped. Following it must never snag on slide().
- A search queue in the Part: 1500 nodes a tick shared by all, first come first served, resumable across copy() with identical results, digested. Old path kept until the new one comes. Reuse buffers.
- `coverSpots(world, foe, threat)`; `followPath(world, foe, to, speed): Walk { WALKING, ARRIVED, STUCK }`.
- `class Fighting : Part` in world.parts["n023"], `Fighting.of(world)[foe]`: sub-state (MOVE, DOWN, UP, OPEN), claimed spot, rounds, path, timers. Copy and digest cover every field.
- Events: own data classes implementing Event (Tell, BlindShot, FoeReload ...).

## Decisions
- Times in whole ticks. Rng only from world.rng, foes in id order. StrictMath for trig.
- Ducked is CROUCH behind low cover. Up is STAND with Posture.PEEK. Behind high cover he hides behind the middle and side-steps to the end to peek. Geometry (lineOfSight, bulletPath) decides protection. No second copy of it.
- foe.aiming is true from the tell until the burst ends.
- Shots go through shootAt(); chance through hitChance() times skill times difficulty skill, clamped 0.02 to 0.95.
- Muzzle check: a round leaves only if the muzzle has a clear line, not just the eye. It is lower and in front, so pick a named, justified height.
- Blind fire: shootAt aims at the live soldier, so use it only when he is within 1 m of lastKnown. Otherwise send the round to lastKnown ourselves. Mark both with an event.
- Difficulty numbers live once, checked against design2/difficulty.json. Damage scaling happens in the rules (N010, applyHit), so that half waits for N010 and is a request.
- insideArc is N012. Until merged, .19 waits for it: do not write a second arc rule.
- Miss first and correct: his first burst at a newly seen target is less sure than later ones. This may only lower chance, and must keep the .16 and .20 numbers true for a settled shooter. Say how in the evidence.
- Bounded work per tick everywhere: cover choice and sight checks are staggered by foe id. Target is well under 2 ms p99 for 200 foes for this whole module.
- No unused options, plain names, comments in a sentence of ordinary English. No model names in commits. Never touch guide/native/ledger/ or golden.txt.
- Commits: `N023.07: Score cover and pick one`, ending with

## Added after the start (fleet README on origin/claude/sherdil-native)
- `tuned(kind: FoeKind, difficulty: Difficulty)` gives a foe's reaction time, skill and damage factor. It is the only place where difficulty applies: nothing else multiplies by a difficulty number. N027 calls it too. Kind numbers are checked against design2/enemies.json and levels against design2/difficulty.json.
- A foe whose `Senses.of(world)[foe].far` is true is skipped: no path search, no cover choice, no gun. Until N021 exists this is `Known.far` (default false). A foe who turns far lets go of his cover claim, drops his queued search and stops aiming, so nothing is held or left hanging. When he turns near again he starts cleanly, with a fresh warning before he fires.

## Decisions after the breaker's probes (details in breaks.md, which wins over the text above)
1. Grid: a cell is open when a body at its centre is clear, and every step between neighbours is tested for BODY_RADIUS clearance too (mask of 8 per cell), so thin walls and small trees block. Round the size up, close cells whose centre is within a body radius of the map edge, use a tiny tolerance at exact clearance. Doorways narrower than the grid can resolve are a documented limit for map authors, with a test that states it.
2. Connected areas are labelled when the grid is built. A target in another area is answered "none" at once, without a search. A foe who gets "none" does not ask again for the same goal until the grid changes or a pause has passed.
3. The grid is stale when the cover count or the last piece's id differs. Never use events for this. Searches in flight restart on the new grid.
4. Cover spots stand 0.45 m from the face of the cover (body centre), not at a cell centre. The final spot must be clear for a body, joined to an open cell in the grid, and verified with lineOfSight from the threat to the ducked foe. Protection is always asked from the threat to the foe. Reject a spot that the threat sees over from high ground.
5. Exposure is computed lazily, cached per search and cell, and each sight check is charged to the same tick budget. Choose the charge from measurement and write down why.
6. Never fire while ducked: an explicit rule, with a test. Every shot not marked blind needs sight both ways.
7. A chance of 0 stays 0. Clamp only a positive chance. Blind chance uses a throwaway standing Soldier at lastKnown, times 0.15, and bulletPath decides the round.
8. The muzzle line starts at the body position at muzzle height (1.4 standing), never ahead of it.
9. Burst timing: whole-number time kept by the foe with the fraction carried, digested. Do not ask for internal access.
10. No shot at a soldier whose health is already 0.
11. Posture goes back to OPEN whenever he leaves his cover.
12. The first burst at a newly seen target has chance x 0.85, later bursts x 1. .16 is checked on a settled shooter, and .20 and .21 report first and settled bursts apart.
13. .20 waits for N012 (the soldier's peek) and N010 (damage scale). Until then the duel runs and prints its numbers with the test player's stance named, and is not called proved.
14. Sort foes by id explicitly.

## Decisions after the reviewer's card audit (details in review-plan.md, wins over the text above)
15. High cover: he hides just inside its end, not behind the middle, so a side-step is short.
16. Sub-state, claim, rounds and reaction survive COMBAT <-> LOST. N022 will call him LOST after 1 s unseen, and he is down longer than that. The test fake behaves this way. Reaction restarts only after 2 s without sight, and time spent ducked or reloading by his own choice does not count. Down, he faces lastKnown. He blind fires only after he has risen and seen nothing.
17. .09: he is never over 2 s unprotected unless he is advancing to a claimed spot. A run may pass 2 s only when no protecting stop lies within 2 s of travel. Being up to shoot from his cover is not open, but is reported. Report both times.
18. "Miss first and correct" stays, because the lead asked for it, at 0.85 for the first burst. The 33 to 43% band is judged on settled rounds; first-burst and overall rates are printed too.
19. Resumable search: store the request and the nodes expanded, and rebuild by replay after a copy, instead of copying and digesting the whole open set. The result must equal the uncopied run.
20. A start or goal in a closed cell uses the nearest open cell that a body can really reach from there.
21. Wood is judged by CoverMaterial.lets, not by hp (a tree has 0 hp and still lets rounds through).
22. foe.aiming is set once at the tell and never re-asserted, so a roll can break the lock.
23. A blind round draws the same number of random values wherever the soldier is.
24. Claims lie at least 2 body radii apart. An occupied or broken spot is dropped on the next AI tick, not at the once-a-second recheck.
25. Surrendered or dead foes release claim, path and trigger, as far foes do.
26. Our own Tell is a stand-in: use N022's startTell and events once merged.
27. The damage factor belongs beside Difficulty in rules (N010). tuned() is the reader. The numbers in n023 are temporary until N010 and N021.04 merge.
28. Extra assertions per pocket: the reviewer's table in review-plan.md is part of each check.

## Lead's rulings ("Decisions of the lead", fleet README at 4a79503c). These win over everything above.
29. fireAt is compared before the peeking half (N008). Peeking foes are fired at.
30. Nobody shoots from a place where he cannot be shot: a direct shot needs a clear line both ways, inside targetFactor (N008). Our "never fire while ducked" stays as behaviour, with no second copy of the rule.
31. trigger() and recover() become public on claude/sherdil-n008. This replaces item 9: each foe owns a real Gun, and trigger() times his bursts, bloom included. Merge n008 before writing .11, once the lead's points 1, 2 and 5 are on it. They are not there yet.
32. N022 takes a route function in withMinds(...). We pass followPath, so keep its shape easy to pass.
33. Blind fire is a public function that N025 can call for a squad's order. Without an order, .18 stands as written. Both use lastKnown and 15 percent.
34. After n008 lands, run the .20 duel. N010 (damage scale) and N012 (guard) may still move its numbers, so rerun it after each.

## Way in for N025 (squads), agreed by the lead
35. `coverScore(world, foe, threat, spot): Double`, public and pure (no rng, no writes). Our own choice uses the same function, so there is one score.
36. `spot` is writable for each foe. He runs there and fights from it. Writing it is a claim, so nobody else may take it, and claims still lie 2 body radii apart. Our own choice never overwrites a valid spot that was given to him.
37. `holds` is writable for each foe. While true he does not relocate by choice, stays down exactly 0.8 s between bursts, and may fire blind at his own lastKnown outside LOST.
38. Holding never pins a man in the open: if his spot is broken, taken or no longer protects him, .08, .09 and .26 still move him. If a given spot cannot be reached, he drops it and chooses for himself.
39. spot and holds are plain data in our Part, copied and digested. Far, dead or surrendered foes clear both.
40. Case to test: four line men in cover, one is given a new spot and three hold. Exactly one moves.

## Walking surface from N022 (will be on claude/sherdil-n022, not there yet)
41. package app.sherdil.ai.minds: `enum Walk { WALKING, ARRIVED, STUCK }`, `typealias Walker = (World, Foe, Vec2, Double) -> Walk`, `walkTo(world, foe, to, speed): Walk` (one tick, straight line, slides, turns at a human rate, ARRIVED within 0.3 m, STUCK count restarts when its goal changes), `Rules.withMinds(walker: Walker = ::walkTo)` which includes withSenses(). followPath has the Walker shape: withMinds(::followPath), calling walkTo for each leg. Our own Walk enum and leg walking go at the merge.
42. ARRIVED within 0.3 m is loose for us. Turning for the next leg 0.3 m early can cut a corner into cover, and stopping 0.3 m short can leave him 0.75 m from cover, outside its protection. Follow legs so neither happens: rerun the .02 slide() proof with walkTo, and settle the last step onto the spot exactly.
43. Minds.of(world)[foe]: `state` (Routine, Suspicious, Alert, Combat, Lost; the last three carry lastKnown), `pose`, `taken`. N022 only turns a man in Combat toward lastKnown and never walks him. On every tick we move or turn a man, set taken = true. Test that nobody moves twice in one tick, or moves while N022 walks him.
44. Names: use these for our stand-ins now, so the merge is small.

## After the review of .01 (accepted at af18e612)
45. A full grid rebuild takes about 6 ms warm for 160 x 220 m with 200 pieces, which breaks the tick budget whenever a crate breaks. When a piece comes or goes, recompute only the cells and steps near it, and keep relabelling of areas cheap. The result must equal a full build. Measure the worst tick with a break in it. The full build happens once, when the run starts, not at the first shot.
46. .02 needs a case that fails without the corner rule in allows(): a slanted step a body could make beside a closed cell. The doorway limit still needs its test.
47. followPath can be called by N022's rule before ours has run, so it must attach() the Part. Nothing written through Fighting.of(world) may be lost on the first tick.
48. .27 case: foe standing at 0 m, low wall at 12 m, prone soldier at 30 m. The eye line clears the 1.0 m top at 1.08 m, the 1.4 m muzzle line is at 0.96 m and is blocked. Worked by hand, so confirm it by running.

## Lead's correction on damage (replaces the damage parts of 27 and of tuned() above)
49. applyHit (N010) multiplies damage to the soldier by Difficulty.damage, once. We pass plain weapon damage. tuned(kind, difficulty) holds only reaction and skill, and no damage number is written in n023. A report may read Difficulty.damage. Once N010 is merged, a test fires one foe round at each level and finds the factor applied exactly once.
50. Until N010 is merged, our foes do full weapon damage. Duel and arena results before that merge must say so.

## Real N021, N022 and N008 are available (trial merge of native + n008 + n022 onto dee0164b: no conflicts, n021/n022/n023 tests pass)
51. Merge origin/claude/sherdil-native, then n008, then n022. The Known/Knows seam goes: use Senses.of(world)[foe] (seesNow, far, lastSeen) and Minds.of(world)[foe] (state with lastKnown). Write to a man only through mindOf(world, foe). Tests set real senses and minds, or play the real chain.
52. Rules.withFighting() = withMinds(::followPath) + our rule. No parameter. Our rule runs after minds in Stage.AI.
53. walkTo says STUCK once, then starts a new 3 s try, so act on it when it comes. Goals less than 0.5 m apart share one count.
54. N008 has made: fireAt before the peeking half, the clear line both ways in targetFactor, trigger() and recover() public.
55. Slow checks: split test classes that do not depend on each other and let Gradle run them in parallel (maxParallelForks 2). Keep every check and seed.

## Lead's decision 9: a route may avoid a front (part of .04, five N024 pockets wait for it)
56. `data class Avoid(val at: Vec2, val heading: Double)`. Cells within 60 degrees of heading and 25 m of `at` cost six times as much. Cells in sight of `at` cost three times as much. Edges count as inside. A cell with both costs six: the larger, not the product.
57. `findPath(grid, from, to, avoid)` for a direct answer, and a writable `avoid: Avoid?` on the foe's fighting state for the queued search, copied and digested. It is what the foe last saw. We never fill it from the live soldier.
58. The ordinary covered search of .04 is the same cost function with only the sight part, from his lastKnown. One cost function, not two.
59. The 1.5x limit belongs to the ordinary covered route only. With avoid set, he takes the avoiding route whatever its length, because a flank is meant to be longer. No route at all still means none.
60. A search takes its avoid when it is asked. A changed avoid means a new search, and he keeps his old path until it arrives. Far, dead or surrendered foes clear avoid.
61. All of it stays inside the 1500 budget with sight checks charged. Report nodes, ticks and worst tick time for the avoid search too, since costs of 3 and 6 widen the search a lot.

## Repair of .03 (rejected at dee0164b). .02 is accepted. Sources: reviewer/rev-src, reviewer/cost-*.txt
62. A request keeps its place in the queue. If its search has not begun, a new goal or avoid only replaces the old one. If it has begun, it finishes, that path is delivered, and then the newest goal is asked for. Changes 60 to match. Tests: one man whose goal moves 5 cm a tick over a long search; one short walk whose goal shifts 1 mm a tick with 59 others asking. Both get answers.
63. Every search is charged a starting cost, measured and explained like the sight charge. 200 men asking for a sealed room must be spread over ticks.
64. Naming the areas again after a grid change is charged to the same tick's budget, so a break tick searches less instead of adding both costs.
65. Several cover changes in a row must not starve searches for good. Test one change every tick for a second, then calm.

## Traps for .05
66. followPath calls attach() and refresh(), since ask() fails without a grid and uses an old one after a cover change.
67. A man who starts 0.2 m from a crate, or up to 69 mm inside cover, steps out first. He is not stuck.
68. After a cover change the old path may run into the new wall. Check the next leg against the new grid, and stop at once where it is blocked.

## New rhythm from the lead, and what it opens (fleet README, "Two joint branches")
69. origin/claude/sherdil-next holds everybody's newest work, N008, N010, N012, N021 and N022 included. Merge it instead of the single branches (replaces 51), and again before every push. It may fail in places that are not ours. Keep both sides' behaviour in a conflict.
70. After a merge that touches what we build on, or a change of our public names, run the tests of native/rules, native/actors, native/ai and native/firstnight once with --continue. Repair what we broke. Report what was already failing on next without us.
71. No longer waiting: N010 (applyHit, damage by level) for .10, .14, .20 and .21, and N012 (guard, insideArc) for .17, .19 and .20. Use the enemy table of N021.04 for skill, reaction, speed and weapon, so no numbers for foe kinds stay in n023. N010 refuses the soldier's hits on a surrendered foe.
72. Lead confirmed: avoid costs six and not eighteen, and has no length limit.
73. Short outputs, slices of files, and only the check a pocket names, plus the whole module every five pockets and before a push.

## After the acceptance of .03 (2b919a8e) and .04 (148fd9df)
74. Losing a piece of cover cannot block a path, so it must not restart a search. Restart only when cover is added. Today one crate swapped every 10 ticks starves long searches (2 answers in 60 s). Copies must still agree: a replayed search needs the grid it began on. Test a steady loss of pieces every 10 ticks, not a storm followed by calm. Do this before .09.
75. .09 gets a test with four flank searches queued ahead of a man in the open. If he exceeds 2 s, runs to cover go before other searches. "First come first served" is a line of the old S013.03 card and not of the acceptance, so record that as a repaired card and keep first come first served within each kind. Flank searches must still finish: test that too.
76. The evidence for .04 says plainly: hidden is preferred at a price of three to one, so a hidden way under 1.5x can be refused when little of the plain way is in view (example: 20 m with 3.2 m in view takes 1.24x and refuses 1.44x). Partly hidden routes can be up to 1.33x worse than the best allowed: 6 of 368 pairs were over 10 percent.
77. The first ticks are slow until the code is warm (36 ms worst in the first second here). Tell the lead: a warm-up belongs in loading. Paced timing is repeated on a quiet machine before .30.

## FIRST: the shortest real fight (lead's top priority, brief section "From stand-ins to one real enemy"). Wins over the order of all other work.
78. Rules.BASE.withFighting() alone makes this happen: a man whose Minds state is Combat asks coverSpots, takes the best by coverScore, runs there with followPath at his kind's speed, ducks, rises as PEEK, waits 0.5 s with his tell, fires one burst with trigger() on his own Gun through shootAt() (or applyHit's path, whichever the rules use now), ducks 0.8 to 1.6 s, and repeats. An empty magazine is refilled ducked after the weapon's reload time. With no cover within 15 m he fires from where he stands.
79. Right from the start, because they are safety and not polish: every choice reads lastKnown, no round without sight both ways and a positive chance, no shot at a dead soldier, none from a far, dead or surrendered foe, times skill from tuned(), and all new state copied and digested.
80. Left for its own pocket: flanked and broken cover (.08, .26), the 2 s rule (.09), first-burst 0.85, blind fire (.18), muzzle (.27), pressing (.23), claims under contest (.25), stop points on long runs.
81. The proof: a test "Real · a man on patrol notices the soldier, takes cover and hits him", from a plain Scenario, nothing set by hand, stepping Rules.BASE.withFighting(). It checks the order (Combat state, then ducked behind cover hidden from the soldier, then a tell at least 0.5 s before the first Shot, then a Hit that lowers his hp) and a time limit worked out from notice time, run, reaction and hit chance, not tuned until green. Use 20 seeds and all must pass within the limit. Adverse cases: with a wall between them the whole time, nobody fires; without our rule, no Shot by a foe.
82. Commits: the pieces that already satisfy a pocket get its own ID with its named test (.05, .06, .07, then .10, .11, .13 as far as they are true). The Real test may be its own commit, N023.11.
83. Then at once: spot and holds behaviour for N025.

## Who drives a man (from N022, branch at 6b815128)
84. Combat and Lost are ours. Routine, Suspicious and Alert are N022's: never take him there. We never write `state`.
85. While we drive him, taken = true on every tick, also when he keeps still. His heading, stance, pose and velocity are then ours to set. Standing still means velocity zero, or a later aim rule thinks he crosses.
86. He turns Lost after 1 s unseen, and ducking or reloading takes longer than that. If we let go then, N022 walks him out of cover to lastKnown at 1.8 m/s. So in the short fight keep driving him in Lost: down, then up. If he rises and sees the soldier he fires. If he does not, he goes down again without a shot, since blind fire is for .18.
87. Lost lasts 6 s, then Alert. When the state is neither Combat nor Lost, drop plan, claim, path, tell and aiming, reset posture to OPEN, and stop setting taken. His rounds stay as they are.
88. On the tick he enters Combat we may start at once: N022 moves nobody on that tick.
89. Skip a man who is far, dead, surrendered or `out` (Mind.out, the lead's decision 11, in N022's next push). Leave one place in the code where `out` is added.

## From the joint-build check at f758821d (n023 34 of 34; the 10 failures elsewhere are not ours)
90. Merge claude/sherdil-next at 8e1c3b02 or later before judging .20: the soldier's peek is halved only from there.
91. Foes decide and hit by hitChance only, never by aimChance.
92. The ground can now stop sight and rounds: bulletPath may stop with stoppedBy == null. Blind fire (.18) handles that. Cover spots (.06) and .17 get a case with a ridge.
93. Skip e3f86d28 when bisecting: its tests do not compile.

## After the review of .06 (accepted), .07 and .14 (rejected) at bdf28682. Probes: reviewer/rev-src/RevSpot*.kt
94. The strength of a spot is what stops a rifle round there: bulletPath(threat, UP, at, DOWN, RIFLE) blocked gives 1, otherwise 0.5. Never the strength of the spot's own piece. Failing case: threat (10,20), foe (30,33.5), low stone Box(30,30,4,0.5), crate Box(28.2,29.4,1,1): he picks (30.35,30.95), which only the crate protects. Ground counts as well.
95. A choice of cover has a longest walk, and each search stops there. Longer spots are refused, and he fires from where he stands. Its search work comes out of the shared tick budget, or few men choose per tick with the rest waiting their turn. Failing case: one choice takes 25 ms and 125,557 nodes beside a 150 m wall. In the budget a man without a spot yet must not freeze.
96. Tests to add: a tree against a rock (.07), and a ridge of 60 x 2 m at 3 m high with no spot and at 1.2 m with spots (.06).
97. The one difficulty table holds reaction, skill, numbers and eases, all four checked against the design. Damage stays in the rules. N027 is asked to drop its copy.
98. Fighting.of(world)[foe] before our first tick returns a throwaway, so a written spot is lost. Offer a public way to write, in the shape of N022's mindOf: fighterOf(world, foe).
99. High-cover spots are seen by a threat who steps 2 m sideways in 13 percent of cases, so .08 and .26 recheck.

## After the breaker's report on the fight and .02 to .04 (tests in breaker/native/ai/n023/src/test/.../BreakFightTest.kt, BreakPathTest.kt)
100. A new fight must not refill a gun. begin() starts DOWN with 0 ticks and hide() then fills an empty magazine at once: first shot 29 ticks later, a reload takes 78. An empty or unfinished reload is carried over, and only a full reload time spent down fills the gun (.12).
101. .04 is reopened. ends() starts only from his own cell since .04, so paths got up to 7 m longer (35.1 m against 28.2 m). Start from every cell he can reach, as at dee0164b. Killing test: "off-centre ends cost little".
102. A covered way must hide him better than the plain one: count the metres in view on both, first and last legs included. In 121 of 771 covered routes he was in view at least as long as on the plain way. Such a route is refused.
103. With avoid set, a small move inside one cell goes straight, not by way of the middle.
104. The whole-map covered and avoid searches of 200 men take up to 41 s to answer all, each tick in budget. Accepted as a worst case, with the number in the evidence. Item 75 protects the man in the open.
105. Missing test: areas joined by a slanted step, on a 2 x 2 m map with a thin post on each side of the slant.
106. Ask N022: a man sent far in the middle of a warning still gets his old Acted(SHOT) when he comes back, without a shot.

## After the review of .05, the fight and the orders at 853250a4 (all three accepted as far as they go)
107. .05: walking code accepted. The pocket stays open until N022 walks men in Routine and Search. Then add a real patrol and a real search round a wall.
108. Item 100 also happens when his cover vanishes in mid-reload, or he goes far and returns. Keep what is left of the reload with the gun (copied, digested), so no path skips it.
109. .16: clamp to 0.02 to 0.95 again after the skill, 0 stays 0 (nishanchi on Sherdil gives 0.956 now). Test the fight's own chance.
110. .15: the first shot comes within one tick of the wanted time on all four levels: 37.8, 27, 21.6, 17.55 ticks for a bandookchi. Now 39, 28, 23, 19. Going from DOWN to LOOK must not cost a tick.
111. .10: test Shot, Noise, Miss and Hit with his id, the exact damage, and the difficulty factor applied exactly once.
112. .11: also test a second weapon with uneven timing (SMG) and high cover. A burst cut short by the end of the magazine is fine: say so in the evidence.
113. .12: noise of radius 5 when the reload starts, no shot meanwhile, exactly 30 rounds after. Without cover he kneels to reload.
114. .13: every rise warns at least 0.5 s before its first shot, and a crouched soldier can hit him in that window. Test one hit.
115. High cover: he keeps PEEK until he is hidden again.
116. A man who found no cover looks again now and then, in his turn and from the budget, or .09 fails (about 25 of 200 stood in the open for good).
117. face() copies N022's internal one. Ask N022 to make it public, then drop ours.
118. Test that far and surrendered men lose spot and holds.

## busy, for N024's grenade wind-up (asked by M14)
119. `Fighter.busy`: another phase sets it on every tick it needs the man's hands (N024: Act.THROW warning, 1.2 s). It works like N022's `taken`: our next fight() obeys it for that one tick and clears it, so a forgotten flag frees him by itself. Copied and digested.
120. While busy he stands still where he is: velocity 0, standing, posture OPEN, aiming false, trigger released, no step, no run, no burst, no warning of ours, no blind fire, no reload progress. We still set taken, so N022 does not walk him.
121. Afterwards he goes on: a run is resumed, a burst or warning that was cut goes to DOWN and is never finished without a new full warning. He keeps spot, holds, rounds, the rest of his reload and his reaction. busy is not standDown().
122. Tests: busy in each of the five steps, for 36 ticks; no shot and no metre moved while busy; no shot within 15 ticks of a new warning after it; busy for a single tick frees him the tick after.

## After the re-review at 59d5ba01: .07 accepted, .14 accepted for our half (open until N027 drops Levels.kt's copy)
123. Evidence for .07: worst choice 25 ms to 0.8 ms; first tick of 200 men 360-490 ms to 10-40 ms on a busy machine. With 15 men starting together the last one chooses by 1.3 s and is hidden by 4.3 to 5.4 s; with 30 men 1.7 s and 6.6 s.
124. .09 is tested with 15 men starting on the same tick. A waiting man who is only in LOOK, with no warning yet, takes his turn. Several cheap choices may share a tick while the budget allows, if that is needed.
125. The fixed price of a choice (200) is low where 120 pieces lie within 15 m: one choice took 7 ms. Charge it by the number of pieces looked at. Do it with 124.
126. A new piece of cover on every tick stops all choices. Recorded, not repaired: nothing planned does that.
127. For .30: with 200 men starting at once, single ticks still reach 10 to 40 ms here. Measure again on a quiet machine, find what is left besides our choice, and warm up while loading.
128. **.18 repair (reviewer's REJECT).** In `fire()`, as soon as he sees the soldier (chance above 0) the plan drops `blind` and `sprayed` goes to 0. If he then loses sight he ducks as in any other burst. BlindTest gets the case: Lost and firing blind at (30, 10), the soldier shows at (30, 9) for 4 ticks and hides; no blind round follows.
129. **blindRound against shootAt.** One test: a good round at a soldier standing in the open, and one behind a crate, gives the same damage, cover damage and events through both. In N023.md, a Request to the rules' owner: split `shootAt` after its accuracy roll, with the second half public (end point, optional target) and `shelterFactor` reachable. Then Blind.kt keeps only its four draws and the 1 m rule.
130. **.18 evidence says plainly:** within 1 m of the old place a good round can damage the crate in front of him and ends on the cover that stops it. That follows from the card. No later phase may let foes read it as knowledge.
131. **.14's named test returns:** "Difficulty · one table equals the design" in native/rules beside the table, reading damage, reaction and skill from design2/difficulty.json. No new table and no change to N027's files.

## After the reviews of busy and .12: both accepted, with small additions
132. **busy outside a fight.** `standDown` returns early without a plan and leaves the mark. Clear `busy` before that return. Test: set once in Routine, it is gone the tick after, and the next fight begins on time.
133. **GunTest gets two cases.** (a) His cover breaks and his `spot` is cleared too, so he goes through `begin()` while empty: still the full reload. (b) busy set on the tick right after his last round, not 40 ticks into the reload.
134. **By reading only: something blocks his way back to cover** and he is empty. He should kneel where he is or choose again, not reload upright beside his cover. Try it with a piece placed on his way back; repair if it happens.
135. **Evidence corrections.** .04: accepted at 148fd9df, then reopened by the breaker (101 to 103, 105). .07: accepted at 59d5ba01; the wall in the committed test is 190 m, not 150 m. .14: our half accepted at 85b57c63, the named test is back (131), N027's `numbers` is still not compared with design2. .18: rejected at cf0c14da, repaired in ece10795. "Nobody walks more than 20 m for cover" holds only for his own choice, a direct order can send him farther. Crowd table: name the committed test or tool that prints it, or say it came from a throwaway probe.
136. **Named tests still missing.** .10: Shot, Noise, Miss and Hit with his id, exact damage, the level's factor once. .11: a second weapon (SMG) and high cover. .13: every rise warns 0.5 s or more before its first shot, with one hit on him inside that window. .16: the fight's own chance, at the bounds and with the skill of a nishanchi on Sherdil. 115 (PEEK until hidden) needs a named test too.
137. **One face(), N022's (replaces 117).** `app.sherdil.ai.minds.face(world, foe, heading)` is public on origin/claude/sherdil-n022 (e6c93058): merge that branch, call it, delete our private copy. A machine gunner then needs up to 90 ticks for half a turn, 179 when pinned. So nobody may shoot in a direction he does not face: check that no round leaves while his heading is off the shot by more than a few degrees, and that a flanked gunner turns first and then warns. The reaction of .15 stays exact for a man who already faces the soldier. Use the merge to see whether patrols walk now (.05) and add a walking patrol to the Real test if they do.
138. **.18, second way in.** The same fault remains if the soldier shows himself during the half second of warning before a blind burst. Repair in one place, before the steps: when the plan is blind and `shotChance` is above 0, drop `blind` and set `sprayed` to 0. That covers TELL and FIRE, so the special line in `fire()` goes. Test in BlindTest: warning for a blind burst, shown at (30, 9) for 4 ticks, then hidden: no blind round follows, for a rifleman and a machine gunner, by his own choice and by an order (`fireBlind`).
139. **Test names follow the cards.** Where a card names an exact Kotlin case (.12, .15, .16, and check every other card), use that name. Evidence: .15 is 17e96ff7, .18 is cf0c14da + ece10795 + the repair of 138, .07, .12, .14 and .16 are accepted, .04 was accepted and is reopened.

## Reactions and moves (.15, .08, .09, .26), after the reviewer's list
140. **.15 repair: the reaction starts again.** Count the ticks he is up and does not see the soldier; ducking and reloading do not count. At 60 or more, the next sight sets `ready` to now plus his reaction. An aimed burst that begins as a blind warning waits for it too. Tests: away 1.9 s (no new wait), 2.1 s and 4 s (full wait), a 6 s LMG reload with the soldier in place (no new wait).
141. **One check for all three pockets:** "does my place still hide me from `lastKnown`?" It runs in every step, RUN included, and never asks the real soldier. He moves only when the place fails, not for a slightly better score. One exception: a burst already in the air is finished, a warning is not. A shot from the old warning may not start a new burst.
142. **Leaving** frees the claim at once and keeps the rest of the reload, `ready`, `holds` and `sprayed`. It ends a blind order in progress. While busy, he frees the claim and leaves on the first free tick. While Lost he does the same from the old `lastKnown`. A piece that breaks ends the place even if another piece still hides him; he may choose that one.
143. **Turns.** A man without protection chooses before one who has some. A choice that finds nothing waits at least 2 s, or until the cover or his `lastKnown` changes, before the next try. A squad that writes the same bad place every tick does not make him start again. A man without a place fights where he is, kneels to reload, and takes a place that comes free (116).
144. **.09, what counts.** Unprotected time runs from the tick he is unprotected with free cover in reach: waiting for his turn, the path queue and turning round all count. Running does not, because a slow man cannot cover 12 m in 2 s, but it is measured and reported for each kind, as is the time he is up at his own cover. He may not stop on the way for more than 2 s together. Cover within 12 m that needs over 20 m of walking counts as none. In N023.md say plainly that this is our reading of the card.
145. **Tests must show real moves.** The soldier walks round, never teleports, and nobody sets `lastKnown`. Every test counts moves, and .09's fails under 20. 15 men starting together, four flank searches ahead (75), cover lost every 10 ticks (74), one blast breaking cover for six men: all get different places at least 0.7 m apart, every tick inside 1,500 nodes. Also equal copies in the middle of a move, no walking while N022 walks him, no shot off his heading (137).
146. Item 17 still stands beside 144: a run may pass 2 s only when no protecting stop lies within 2 s of travel.

## After the review of 9feac71c: .10, .11, .12, .13, .18 and busy accepted
147. **.09 wording.** 144 and 146 together: waiting, queueing and turning count, and so does a run past 2 s when a protecting stop lay within 2 s of travel: he goes through that stop. The test fails when such a stop was skipped and prints the longest run for each kind. A longer run with no stop on the way misses the literal card: N023.md calls that a **deviation from the card** and not a reading of it, with the reason (12 m takes a machine gunner 4.6 s).
148. **A sighting cancels an order for blind fire too:** where `blind` is dropped from the plan, set `fighter.blind = false`. A squad can order again. Update the KDoc of `fireBlind` and add it to the case of 138.
149. Evidence still to fix: a row for .13; .11 is closed by eeaee03d; .12 adds 9f00c723; .18 adds ece10795 and 94aab2e6.

## Green round (lead, decision 23) and the review of 366e1556
150. **Branches for now.** The lead asked N021 to N023 to push only repairs and functions that change no behaviour until the enemy tests are green on sherdil-next. So `claude/sherdil-n023` in /home/user/sherdil keeps the new behaviour (.08, .26, .09, 148, ...) and is **not pushed**. Repairs go on the local branch `n023-repairs` (worktree scratchpad/repairs), which I push to origin/claude/sherdil-n023. The builder merges it back often.
151. **On n023-repairs already (44d9e7ea, by me):** a man with `Mind.out` keeps his route and `avoid`, near or far; `takeGun(world, foe)` and `giveGun(world, foe, gun)`; an unarmed man does not fight. OutTest.
152. **.15 repair, on n023-repairs:** the restart in `Plan.look()` also sets `fired = 0` and `foe.aiming = false`. Test: the soldier appears during the second blind burst, and the next aimed burst is full (bandookchi 3, machine gunner 8).
153. **LOOK never hangs, on n023-repairs:** while he does not face the place his `ticks` run down, then he ducks and goes on turning. The wait for `ready` stays its own line after it. Test: the soldier circles a machine gunner behind cover at 60 deg/s, starting 0.5 rad behind him: never more than about 1 s in LOOK together.
154. **aimChance, asked by M03, on n023-repairs:** `shootAt` only when the chance is above 0 (done); the round keeps `hitChance`; whether he warns at all is judged by `aimChance` times his skill against the weapon's `fireAt`, so a soldier who peeks is still worth a shot. Measure first: for every kind and level, from which distance he would no longer fire. If a man in his normal range would fall silent for good, do not switch it on: send me the table. Test too that `foe.aiming` is true only from an aimed warning to the end of its burst, and false in a blind one.
155. **PartCodec for Fighting** (N034 request 3), on n023-repairs: I write it. The builder raises its version only when a pushed layout changes, and adds the new fields of .08 (`tried`, `changed`) when merging.
156. **Pushed on n023-repairs (0943e98f):** FightingCodec + SaveTest, `giveGun` returns a Boolean (refuses a launcher, a gun another foe holds, a dead man), unarmed men keep their route, the digest covers every gun field, `refresh` starts from the pieces a save brought. When merging into claude/sherdil-n023: add `tried` and `changed` to the codec and to SaveTest, take `waits` out, and keep version 1, because no save has shipped. SaveTest names any field that is forgotten.
157. **154 is closed: not switched on.** With `fireAt` most kinds would fall silent for good. N023.md gets the builder's table and a Request to N008: a value of its own for foes, if one is wanted. We keep hitChance above 0.
158. Requests for N023.md: `Gun.digest` public (rules), `SaveWriter.gun`/`SaveReader.gun` public (N034), so neither list of gun fields stands twice. N025: a man may be unarmed; say if a public `isArmed` is wanted.

## The lead's answers after 0943e98f
159. **No side branch.** Everything goes to claude/sherdil-n023. .08 and .26 are the repair of a fault the lead reported (a man keeps PEEK in the open after his cover is gone), so they may be pushed once the n024 to n027 tests are no worse with them than on sherdil-next without them.
160. **Shot at from beyond his sight (decision 29, M12's request; first in line, by the builder).** At 70 to 78 m the INSAS reaches 80 m and a bandookchi sees 45 m. Eight turned-away men turn, walk at 1.8 m/s over open ground and all die with 0 to 6 rounds back. A man in Alert whose clue is a shot, a hit or a near miss from beyond his sight goes to cover against that direction at his own speed: `mindOf(world, foe).taken = true` every tick, N022 keeps his state and timer, and may search on from there. The direction comes from his clue only, never from the real soldier. He does not fire without seeing. Unprotected with no cover in reach: he drops low. Failing test first with M12's numbers: eight men at 70 to 78 m, 20 seeds; count who is alive after 22 s, who is behind cover, metres walked in the open. Decide with N022's public fields; if a field is missing, name it to me and I ask M12.
161. **.09 and the machine gunner's slow turn.** No second deviation. A man on his way to cover who does not face his way yet moves along the path at half speed while he turns (our own sidestep along the path, not walkTo), like a man backing into cover. Measure again. Only what is left after that is a deviation.
162. **Saving a running search.** A repeat can differ from the original only when cover went away during that very search. Accept that: a loaded search starts again with `spent` on today's grid, the KDoc of FightingCodec says so, and SaveTest's case with cover removed just before the save asserts that everybody still gets his way, not equal fingerprints. All other cases stay equal tick for tick.
163. **I am doing now on n023-repairs:** far calm men keep their route and request; searches of men who fight go first; `bestSpot` skips places in the front of `avoid` (N024's request).

## Review of 0943e98f (accepted) and .08 at 4a253a22 (one fault)
164. **Turns to choose.** Men without cover in reach, who may look again each time `lastKnown` moves 1 m, take every turn by id, and a man with a higher id waits for ever (20 men: up to 337 ticks). Whoever looked longest ago goes first: `mayChoose` first asks whether he has a reason to look; if so and he may not now, keep the smallest `tried?.tick ?: -1` of those turned away; next tick only men with that value or a smaller one may choose; it rolls over in `search` where `owed` is reset. Both numbers in copy, digest, codec, SaveTest. Test: 20 men, the last one has a place within 30 ticks.
165. **A man who waits for his turn begins no warning** (otherwise up to 23 more ticks in the open).
166. **Tests to add:** cancelTell on leaving; pause frees the claim of a bad place; one blast for six men (different places 0.8 m apart, 1,500 nodes); cover changing every 10 ticks with equal copies; a reload carried to a new place. SaveTest: a circle on the map, and the part carried through bytes, copied, and through bytes again before anyone plays.
167. **Merged for you:** 7f3e09fb in scratchpad/check2 is f4c6b96a + n023-repairs ee52e8c2 (far men keep their way, fighters' searches first, bestSpot with `avoid`). Merge it.
168. **A cleared `spot` still means "choose again".** N024's Flanker.kt sets `fighter.spot = null` when the man has arrived at the soldier's side, and its FlankerTest "at the side he takes cover ..." fails with .08. So: `spot` null while his plan has one = the old place is given up and he chooses again, once (not in UP; a burst or warning ends first). Only a non-null order that is no good changes nothing. Correct the .08 row and the KDoc of `Fighter.spot`. The failing test in N024 is the proof; run :n024:test for it.

## The round is open again (lead). Order: 164-168, push, 169, .09, then the rest
169. **Decision 35: a warning is not switched off by ducking.** A man who has seen the soldier for more than half of his aimed warning (8 ticks or more of 15) when he disappears still finishes the warning and fires the burst he announced, at the place where he last saw him, with blindRound (so with nothing but what he saw). Hard cover stops it, thin cover wears down, N024 counts it as near rounds. Seen for half or less: he drops the burst as today. If the soldier shows himself again in time, it is an ordinary aimed burst. 138 and 148 stand: a burst that began as a blind one still ends at a sighting. `aiming` stays true during such a warning and burst. It counts neither as `sprayed` nor as an order. Failing test first. Measure before and after: a player who ducks within 0.3 s of every warning and stays down half a second: rounds fired at him a minute, his health lost, 20 seeds, behind hard and behind thin cover. He may not lose health behind hard cover.
170. **160, what M12 adds:** his own test world has no cover at all (soldier (50, 110), eight men at (40 + 3i, 110 - gap), gap 70 and 78, seeds 1 to 3). Report that case too, lying down. Hold him while rounds still come and let go only when it is quiet: we have 6 s. After that N022 walks him on at 1.8 m/s over the same ground: say in the evidence what happens then.
171. **For N024, after .09:** (a) an open place as an order: `openSpot(at)` or the like, he goes there, stands and fights from there, and begin() does not replace it while it is free and in reach; it counts as "no cover" for .09, in N023.md; tell me the name. (b) `Grid.joins(from, to)` public.
172. **For N021, after merging their c9dd149b (or a sherdil-next that has it):** one test, `assertNoCheating(Rules.BASE.withFighting())`.

## Breaker, long battles at dbca85d9 (192 + 60 battles: the reload count, warnings and claims hold)
173. **He reloads standing, in PEEK, in full view, when his place behind cover is taken while he is up** (every one of 78 ticks). `step()` answers true when he is blocked, so `hide()` reloads at the peek place. Rule: blocked on the way back = he is not behind cover; the place is no good for him and he chooses again (as with cover that does not protect); without another he kneels to reload as in the open. Repro: STONE_WALL_HIGH Box(28.5, 30, 3, .8), bandookchi (30, 34), soldier (30, 10), seed 1; at his first FIRE set rounds to 1 and put a CRATE .5 x .5 on `spot.at`. Failing test first.
174. He stays and reloads at a place that no longer hides him: done with .08; the breaker rechecks. A blind burst without `aiming`: 148 ends such a burst at a sighting, and 169 keeps `aiming` for the announced one, so nothing more to do.
175. **Saving a running search** is with me (replaces 162): the codec saves the search itself; `loaded` goes, the grid is built while reading.
176. **A hit or a near miss from beyond earshot** (M12, for item 160, once N021's c83ce34b is merged): `heard` then has radius 0, blur 15 and a place 30 m off in the direction of the round. A clue is a shot when `heard.radius >= ALARM_METRES || heard.radius == 0.0`. For radius 0 there is no distance test: he takes cover against that direction whenever he does not see the soldier. Check in N021's code that nothing else writes radius 0. Test: the eight men, shot at with a gun too quiet to hear.
177. **One tick too fast** (M04): a sniper fires 53 ticks after his last round, the .338 needs 54, because TELL lets go of the trigger and fire() pulls it again in the same tick. Failing test: `git show origin/claude/sherdil-n009:guide/native/evidence/Claude/N009-FoeRateTest.kt.txt`, as a test in our module. Repair: `val fires = plan.step == FIRE || plan.step == TELL && world.events.any { it == Acted(foe.id, Act.SHOT) }`; `if (!fires) trigger(gun, held = false)`; `TELL -> if (fires) fire(...) else plan`. Take FoeAmmoTest along too.

## Breaker at 74a27c2b (faults 1, 2 and 4 of before are closed; far shots, broken cover and reloads hold)
178. **173 needs no repair**: at 74a27c2b he drops the blocked place and kneels. Keep only the test, if it is written.
179. **Corrects 174.** A burst that began as a blind WARNING and turned into an aimed one (he saw the soldier during the warning) still has `aiming` false, 807 shots in 1-minute battles, so the player's aim does not prefer him. Set `foe.aiming = true` where `blind` is dropped in TELL or FIRE. Failing test: breaker's BreakKillTest `an aimed burst that began as a blind warning shows that he aims`.
180. **He warns with an empty gun**: 0 rounds, seen again after 60 or more unseen ticks: look() sends him from FIRE to LOOK, he stays up and warns and does not fire. With 0 rounds he goes DOWN. Failing test: BreakKillTest `nobody warns with an empty gun`.
181. **On the tick we take a man over from Alert he moves twice** (N022 has walked him already; 5.8 m/s for one tick). Low priority: do not walk him in that tick if he has moved. If the clean place for it is N022, write it as a request.
182. For N022 (sent): a machine gunner searches at 1.8 m/s, his own top speed is 1.6.

## Review at 74a27c2b: .26, item 74 and the far men accepted; 160 has one fault
183. **Beyond his sight, but the soldier may lie down.** canSee halves the range for a prone soldier, so at 40 m eight men walk upright to a prone soldier who shoots: 0 of 48 alive. He cannot know how the soldier lies: compare with `visionRange(...) * Stance.PRONE.row.sight`. Failing test: soldier prone at 40 m, cover 4 m from each man (33 of 48 alive in the trial).
184. **A mate's report does not end it.** `heard` holds only the last sound, and a shout (radius 25) replaces the shot. Remember the tick of the last far shot in Fighter (copy, digest, codec, SaveTest). This also carries 176.
185. **Additions to 169**, agreed with the reviewer: (a) if he ducks while an earned burst is in the air, the rest of it goes to the last seen place too; (b) count the ticks he saw him within THIS warning, not in a row, from zero for each warning; (c) a mark of its own, not `blind = true` (no end at a sighting, no `sprayed`, `aiming` stays); (d) it falls away in pause, duck, when he leaves a bad place and at the 2 s restart; (e) if his place fails during it, 141 wins: he leaves and the warning is taken back; (f) tests of .18 and 138 leave out only bursts that began blind; check what N024 does with BlindShot; (g) Combat may turn to Lost in a long burst, the target stays the same place; (h) test hard cover with a soldier who only crouches, and one who steps less than 1 m aside.
186. **Asked the lead:** should a man behind cover stay down as long as he is in Alert, instead of 6 s? With low walls 25 to 30 of 48 live after 60 s, lying in the open 44 to 45, because all deaths come when they get up. Until the answer: 6 s. Put the table in N023.md.
187. Order now: finish the merge, send the id, then 183 and 184, 177, 179, 180, then 169 with 185, then .09, 171.
188. **For N024 .16, after 169 and before .09's rest** (`Mind.slowed` of N022 says that he is pinned): (1) shotChance and blindChance give half, after the clamp, while slowed; (2) in `hide` he stays DOWN while slowed and does not go on to LOOK; who is up finishes his burst. He must rise again when the fire stops (test it: slowed for 3 s, then free: he is up within his usual wait). His reload goes on while he is down. Lying from far shots stays as it is. Check `slowed`'s KDoc for what else sets it.
     (188 needs `Mind.slowed` public in N022: requested from M12. Until it is in the joint branch, leave 188 waiting.)
     181, settled with M12: in the tick in which we take a man over whom N022 has just walked, we only claim him and leave him where he stands. 188: the public getter of `slowed` comes with N022's next push.

## Lead's decisions, latest
189. **Decision 45 answers 186.** A man behind cover stays down until about 15 s after the last far shot, and they do not all come out in the same second (spread by `world.rng` once at the shot, or fixed by his id: say 13 to 17 s). A man without cover keeps 6 s unless the numbers say otherwise. Together with 183 and 184. Measure the low walls again: alive after 60 s.
190. **Warnings that end in a shot.** M05's film of N026's breaking scene: 9 rounds in 17 s, many SHOT warnings without a shot. Measure on the whole chain (`Rules.BASE` with everything to N027, N026's breakingScene and M12's fights, 20 seeds): warnings given, warnings that end in a round, and the reason of each that does not (sight lost, left his place, duck, busy, dead, gave up). Before and after 169. A warning may not be common and empty: it teaches the player to ignore warnings. The breaker measures.
191. **No standing upright in the open.** The same film shows living men walk to a place in the open, 18 to 22 m from him, and stand there upright. In the open without cover a man kneels when he is not firing (between bursts and while he waits), or he moves. Find out first who sends them there (N024's open place, N025's plan, or our own choice). Kneeling to fire is also fine if his chance to hit stays the same. Failing test first.
192. **Order:** merge, id; 183, 184, 189; 177, 179, 180; 169 with 185; 191; 188 when N022's getter is in; .09's rest; 171, 172, 176, 181.

## Requests that came at 01:28 to 01:41 (who does what)
193. **169 is now decision 48 in full:** once ANY burst has begun he finishes it, also when the soldier ducks after round 1; the rest goes to the last seen place. This replaces S013.17 in this one point (write the deviation in N023.md). M05 measured 178 of 299 silent warnings past half over 24 seeds and films it again. BUILDER, now.
194. **191 in full (M05):** a man in the open does not "duck" standing up for 0.8 to 1.6 s. S013.09: without cover he stays and fires. In the open he kneels while DOWN, and as soon as he sees the soldier and has waited 0.4 s he goes on to LOOK. Nobody stands or kneels in the open for 3 s in sight of the soldier without a warning (after his reaction). Failing test: over seeds, the longest span in which he sees the soldier and neither warns, fires nor reloads. BUILDER, after 193.
195. **Bodies (decision 50, M19's BreakStandTest):** in followPath a man goes round another living man within about 0.7 m or waits for him, civilians and prisoners too, steps round the dead where there is room, nobody blocks a door for ever; two men in the open never fight from one spot. 200 men stay under 4 ms p99. COORDINATOR, now (Walk.kt, and in Combat.kt only the place of a man without cover).
196. **The dark (decision 49):** between equal places a man takes the dark one; he never pauses under a lamp while Alert. Only a gunner may spray at a sound. BUILDER, after 194.
197. **Reads for M02:** `reloadLeft(world, foe): Int?` and a read of the gun in his hands that changes nothing. COORDINATOR.
198. **Save:** round pieces in SaveTest's second test, public `gun()` of the save module once merged (ad521063). COORDINATOR. `shootAt` takes the Gun since M11's 6e111057 (comes by merge).
199. **status/N023.csv**, 30 rows `pocket,state,commit,waits_for` (proved, built, waits, open), checked by `python3 -B guide/native/fleet/status.py`. COORDINATOR.
200. M05's man who never looks again for cover: done with .08 (`tried`, `changed`); the breaker rechecks on the new commit. 188: `Mind.slowed` is readable since N022's 9fd6d535.

## Review of 19ab8711: .08 and the exact save accepted, .09 rejected
201. **.09, running counts and stops are still passed** (147; reviewer's probe `RevOpen.kt`, trial `/tmp/claude-0/s/987906204020/scratchpad/reviewer/trial.diff`, take from it what is good). (a) bestSpot counts the run WITH the turn: places reachable in 2 s first, then by metres, then all. (b) On a run to cover without `avoid` he takes the shortest way, not the hidden one. (c) A running man chooses again when a stop would hide him sooner by at least half a second than his present place, through the same turns (164), so he does not dither. (d) OpenTest counts the whole open stretch, running and turning included, and fails when it passes 60 ticks although a stop could have hidden him by tick 55. Numbers per kind and the deviation in N023.md.
202. Two mutants of .08 live: `rank` 0 made 1, and the hidden man's later turn (`+ if (hidden) LOOK_AGAIN_TICKS`). Give each a test, or take it out.
203. Order now: 194, 201 with 202, 196, 188, 171, then .04, .17 and .19 to .30.

## 02:07: the most urgent now (lead, M05)
204. **Nobody lies in the open and waits to be shot.** Since 160 seven men in N026's scene (no cover, dark, soldier 30 m away, sight 22.5 m) lie flat for a median of 13.7 s, up to 35.8 s, never see him, never fire, and all die. New rule for an Alert man under shots from beyond his sight who has no cover within reach (15 m): he goes flat for 1 to 2 s, then DASHES 2 to 4 s at his running speed, then goes flat again. Where to:
   (a) to the nearest cover farther away, if there is any within about 60 m (cheap: nearest piece by distance that hides from the clue; one path search; not a full bestSpot);
   (b) else, clue within 45 m (his gun reaches): towards the place he heard, slanting to one side by id, until he sees the soldier and the ordinary fight begins;
   (c) else back, away from the clue, out of the light, until he is 15 s without a shot or beyond about 90 m.
   Of two neighbours within 10 m only one dashes at a time, and nobody waits longer than 2 s for that. Ids, counters and clue only, nothing of the real soldier. All new state copied, digested, saved. Failing tests first: (1) N026's breakingScene over 24 seeds: longest time flat without a shot or a dash at most 3 s, and most men see the soldier or fire before they die (now 0 of 112); (2) M12's 8 men at 70 to 78 m without cover: report alive after 22 s and 60 s, they may be fewer than when lying, but more than before 160 (11 of 160 at 22 s); (3) with rocks near, 160's numbers stay. Watch the budget.
205. **Blind misses fly through walls** (M06: 109 of 372). COORDINATOR takes it on n023-bodies (Blind.kt).
206. **A blind burst announced just before Lost ends** fires nothing (37 in 100 fights). Needs N022's LOST_TICKS; diffs on origin/claude/sherdil-n011, guide/native/evidence/Claude/review-ai/. Later, with M12.
207. Order: 204 (park 201 as a local diff if it is not nearly done), 201 with 202, 196, 188, 171, 206.
208. **Decision 59 completes 204: whoever is shot at does not walk.** All of 204 holds in ALERT (that is where our far-shot rule lives) and in Combat and Lost. (a) From the shot until about 15 s after the last one he is ours (`taken`), at any distance at which he cannot be sure to see the shooter; N022's 1.8 m/s search never moves him in that time. (b) He goes from cover to cover TOWARDS the place he heard: from good cover, once he has been down 3 to 5 s, he dashes 2 to 4 s to the next cover nearer to the clue, while at least one mate within 15 m is down or fires (a man alone may go too). No next cover within one dash: he stays in the cover he has (decision 45). (c) Once he sees the soldier the ordinary fight begins. (d) Without any cover: 204 (a) to (c), and back out of the light only where his gun does not reach. Measure: M19's three ways get cover between 40 and 22 m; how many of N men get from 40 m to their own sight (now 0 of 259), and 160's table again.

## Review of 4485ab78: behaviour accepted; tests to tighten
209. (builder, small, with 208 or right after) (a) "nobody fires at a place where the soldier died" is empty: set hp to 0 one tick before the round, and add a case in mid-burst; removing `&& world.soldier.hp > 0.0` must fail. (b) `seen = 0, kept = false` in `pause` and in the 2 s restart: one case each (busy after 9 seen ticks; unseen 2 s, then a new warning seen only 3 ticks fires nothing). (c) N023.md: "a burst that began blind still ends at a sighting" means it goes on as an aimed one, and if he ducks again the rest is dropped unless he was seen 8 ticks: name it as an exception to 193. (d) balance row: N026's scene 518f138e -> 595ad8a5: warnings ending in a round 86 % -> 96 %, soldier fell 15 -> 9 of 40, health lost 2,527 -> 1,672.
210. N027's CoverRun (cover worth nothing) and LadderRun: COORDINATOR looks for the cause.
211. (Cause for 210) On 595ad8a5 + sherdil-next: far rule of 31cbd894 is the main cause. With `visionRange` without the prone factor and 4 s instead of 13 s hidden, LadderRun and CoverRun pass (38 and 20 of 40; joint branch 36 and 24). Without the earned burst nothing changes. So 208 must cure it: gate for our push is LadderRun and CoverRun green, and N026's story at least 32 of 40 lives. The 3 to 5 s down count from the moment he reached the cover, not from the last shot. In the ring between prone and standing sight he may look out from his cover. Command: `native/rules/gradlew -p native/ai :n027:test --tests '*CoverRun' --tests '*LadderRun' --max-workers=2` (one minute), on a merge with origin/claude/sherdil-next; n023-bodies already is one.
212. (Lead, M16) One question separates going from lying: **can he reach, within a few dashes (about 3, so 30 m), a cover or a place from which his gun reaches the place he heard?** Yes: he goes (204, 208). No (75 m, no cover): he stays flat or leaves the light; lying still is right there (160 of 160 live, against 4 without the rule), so he does not dash about. Replaces 204 (c) and the 129 of 160 at 70 m. Proof: M16's test in /tmp/claude-0/s/987906204020/scratchpad/n026.patch and our FarShotTest, both.

## Breaker on 41203002f (dash), and small things done by the coordinator
213. Repair in 204/208: (A) `claimed()` counts the goals of running dashes (`dash.to`) too: 903 pairs ran to one place. (B) DECIDED: "never two neighbours at once" goes before "nobody waits longer than 2 s". A dash lasts at most 2.5 s; a man waits while a neighbour within 10 m runs, at most 3 s, and whoever has waited longest goes first (then id). DashTest measures at 10 m. (D) No going to and fro: a goal is kept until reached or lost (map 2 seed 9 foe 104). (E) look at the dash that ended after 8 ticks (map 3 seed 10 tick 552 foe 107). (F) a dash does not begin with an empty gun while the reload can be finished down here within 2 s. Audit: breaker/native/ai/n023/build/keep/BreakDashTest.kt.txt.
214. 181 (no double step on the takeover tick, also not by a dash) and 188 (pinned: half chance, stays down) are done by the COORDINATOR on local branch `n023-slowed`, with PinnedTest. Do not do them again.
215. Breaker's killing tests: local branch `breaker/n023-kill-tests` (4b298b428). Coordinator merges.
216. M12: his 30 to 45 s Alert starts over with every shot, also while `taken`; `pressTicks` comes public. Never take a man whom N025 has made a caller; never touch `Mind.out`.
217. Gate of the lead for our push: the open is worse than cover on every level (CoverRun), Rangroot fights last under 90 s, no night without enemy rounds.

## Review: 31cbd894 and 491f4273 accepted, 41203002f rejected (zigzag)
218. The reviewer's tried repair /tmp/claude-0/s/987906204020/scratchpad/reviewer/trial-dash.diff cures 213 (A) and most of (D): the flat Dash keeps `to` and goes on there while it hides him and is free; farCover leaves out goals of other dashing men. Same place 20,814 man-ticks -> 0, turns A-B-A 20 -> 8. Check it against f3d5beaed and take what is still needed.
219. Mutants of the dash that live, one test each or take the code out: `farCover` removed (put cover to the side or in front, not behind), no light rule, no SAFE_METRES, `back`, the hidden way instead of the shortest, no charge in `owed`.

## 02:58: the ring between prone and standing sight, measured on all levels
220. LadderRun wins of 40: joint branch 36, 24, 7, 2. With the ring (n023-slowed 45ec30e94) 22, 4, 0, 0, PaceRun red. Without the prone factor 36, 21, 11, 8, and CoverRun, LadderRun, PaceRun all green; cover better than the open on Rangroot and Jawan (13 against 17 and 19; 2 against 5 and 5). N026's story: 24 with, 26 without (32 wanted), so that has another cause. Blind bursts and earned bursts: hardly any effect.
221. **To try first (builder, before 218):** in the ring he does not take cover at the first shot. Within his standing sight he expects to see who fires. Only when he has heard shots for about 3 s (say 2.5 to 3.5 by id) and still sees nobody does he conclude that the man lies or hides, and then 204/208 hold for him as beyond his sight. Beyond standing sight nothing changes. Whoever is HIT or feels a round (radius 0) may conclude it at once. Needs the tick of the first shot of this series (a gap of more than 6 s begins a new one): copy, digest, codec, before `role`. No real soldier in it. Measure: LadderRun, CoverRun, PaceRun; soldier prone at 40 m (41 of 48 alive with the ring, 0 of 48 before); M19's men from 40 to 22 m. If the ladder is green and prone at 40 m keeps most men alive, this is the answer; else the choice goes to the lead (ring only on higher levels).
222. N026's story 26 of 40 without the ring, 31 at 595ad8a5: find which of 194, 204, 208 costs it. COORDINATOR.
223. (222 answered) N026's story: 24 as it is, 26 ring off, 29 with the whole far rule off, 35 with armour 1 and ring off. No single rule; the scene belongs to M16, who has the numbers. Going up from cover to cover (moveUp) off makes the ladder worse (18, 1), so it stays.
224. LEAD DECIDED 03:00: prone factor off (men within their own standing sight do not hide from shots). 221 later as its own commit, only if better by the same table.
225. Breaker on crowds (COORDINATOR, right after the push): (1) two men walk on inside each other after a squeeze (33 s); (2) a queue of 20 for one taken goal stands for ever beyond 4 m and answers WALKING; (3) "arrived" up to 4 m short because somebody walks over his goal; (4) a man in a dash waits 3 s upright behind somebody. Tests: breaker/native/ai/n023/build/keep/BreakCrowdTest.kt.txt.
226. Crowd faults 1 to 3 of 225 repaired on branch n023-crowd. Left: 200 men in ONE door jam in pairs for up to 20 s but all get through; whole rules seed 12: foes 103 and 101 stand 0.49 m apart for 88 s in a fight (103 in Alert without a plan, foes immortal there). Fault 4 (dash waits upright up to 3 s behind somebody) is the BUILDER's: whoever is held up for more than half a second in a dash goes down where he is hidden or picks another place.
227. Reviewer on dc34790fe: (1) man takes cover inside a civilian [COORDINATOR, repaired], (3) to and fro between two covers in Alert because each shot is heard elsewhere: he keeps his run while the cover exists [COORDINATOR, repaired]; (2) a run to cover stops in the open where he crosses his own sight (7 to 64 of 64 men, one man 139 times): repair makes Ladder 30, 9, 0, 0 and PaceRun red, so the lead decides; (4) living mutants: PinnedTest one step a tick (scene: high walls, 47 m, seed 1, tick 242, man 101), `!mind.slowed` before moveUp, in moveUp "all mates run" and `fighter.holds`, `if (!dashes && !covered) fighter.dash = null` [BUILDER].
228. LadderRun with 320 seeds: dc34790fe 281, 117, 65, 30; with crowds repaired 274, 114, 64, 33. 40 seeds are too few to order the two hardest levels. Never judge a ladder on 40.

## 03:58: lead's order
229. DECISION 78: whoever has begun a run to cover finishes it, also inside his own sight. Own commit. Harder is fine. COORDINATOR. (221 is dropped.)
230. DashTest "of two neighbours only one runs at a time" is red on the newest sherdil-next (30 of 268 ticks). COORDINATOR, first.
231. STAIRS (BUILDER, now; M07 waits). M07's rule is in sherdil-next: Decks.kt, `world.stepTo(from, to, raised, stairs = true): Double?`, pieces of at most 0.1 m, hand the new height on; `world.pace(body, speed)`. (a) Grid.kt knows cover only: solid decks (`world.decks`, `deck.solid`, `deck.box`) are closed for a man on the ground, the foot of the stair (`Deck.Stair.footAt`, `headAt`) is the only way in, the roof is reached from there; room and roof lie over each other, so a route needs height beside place. Probes on the hut of DecksTest, followPath, 900 ticks: west to east through the stair's box he must arrive (today STUCK); yard to roof he must go up; below the foot to the landing arrives already. (b) Blind.kt:56-58 and :76: the stand-in soldier has raised 0; give him the height he was last seen at. (c) fighters run on the stair (Combat.kt, look for walkTo/speed): use world.pace. At most 1.5 m/s there (decision 79). Maps without decks must behave exactly as before (same digests).
232. M05's films: six men in Alert leave cover in the same tick every 6.4 s (seed 8 from tick 6665, before 59; M05 says 0.0 to 0.2 a night now); men flat in the open 13 % of the time by the hut and in the yard. REVIEWER.
233. M12: pressTicks is in (206 can be built). M04: Grid.renamed changed in his branch, take his form. M15: keep THEIR TalkTest. M12: OpenTest skipped 3 to 5 stops on 60 fights (seeds 5 to 64); check with 201.
