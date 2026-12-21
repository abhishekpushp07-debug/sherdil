Converged 2026-12-21

# P005 Geometry and random numbers: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P005.01 [SOL] [T1] Test normalising the zero vector
- [x] P005.02 [SOL] [T1] Test normalised length and direction
- [x] P005.03 [SOL] [T1] Test clamp inside and outside bounds
- [x] P005.04 [SOL] [T1] Pin clamp behaviour with reversed bounds
- [x] P005.05 [SOL] [T1] Test angle difference at plus and minus pi
- [x] P005.06 [SOL] [T1] Test angle difference over many turns
- [x] P005.07 [SOL] [T1] Test segment distance at and past the ends
- [x] P005.08 [SOL] [T1] Test a segment with equal ends
- [x] P005.09 [SOL] [T1] Test distance symmetry
- [x] P005.10 [SOL] [T1] Test the average of ten thousand draws
- [x] P005.11 [SOL] [T1] Test that rndInt never returns n
- [x] P005.12 [SOL] [T1] Test that pick refuses an empty list
- [x] P005.13 [SOL] [T1] Test the bounds of rndRange
- [x] P005.14 [ASTRA] [T1] Add a function that rotates a vector
- [x] P005.15 [SOL] [T1] Test that rotation keeps length and undoes
- [x] P005.16 [ASTRA] [T1] Add a point in rectangle test
- [x] P005.17 [SOL] [T1] Test rectangle edges and corners
- [x] P005.18 [ASTRA] [T3] Use dist for the push out in movement
- [x] P005.19 [ASTRA] [T3] Use dist for the stick length
- [x] P005.20 [SOL] [T5] Document the basic helpers with examples
- [x] P005.21 [SOL] [T5] Document the angle helpers with examples
- [x] P005.22 [SOL] [T5] Document the shape helpers with examples
- [x] P005.23 [SOL] [T5] Document the random helpers with examples
- [x] P005.24 [SOL] [T1] Prove the written examples are true
- [x] P005.25 [SOL] [T2] Phase gate: confirm phase 5 is complete

### P005.01  Test normalising the zero vector   [SOL] [T1]
Goal:   Normalising a zero or tiny vector gives zero and never a broken number.
Read:   src/core/geom.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: norm of zero is zero" in test/app/geom.test.ts. 2. Assert norm of 0, 0 is exactly x 0 and y 0. 3. Assert a vector of size 1e-12 also gives zero. 4. Assert neither result contains NaN.
Check:  npm run test:one -- "geom: norm of zero is zero"
Expect: 1 pass, 0 fail
If stuck: Use deepEqual on the whole object, because minus zero and zero print differently.

### P005.02  Test normalised length and direction   [SOL] [T1]
Goal:   A normalised vector has length one and keeps its direction.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: norm has length one" in test/app/geom.test.ts. 2. Assert norm of 3, 4 is close to 0.6, 0.8. 3. Check negative and very large inputs give length within 1e-9 of one. 4. Assert the signs of both parts are kept.
Check:  npm run test:one -- "geom: norm has length one"
Expect: 1 pass, 0 fail
If stuck: Compare with a small tolerance, not with exact equality.

### P005.03  Test clamp inside and outside bounds   [SOL] [T1]
Goal:   Clamp returns the value inside the range and the nearest bound outside it.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: clamp keeps values in range" in test/app/geom.test.ts. 2. Assert a value inside stays the same. 3. Assert values below and above give the low and high bound. 4. Assert a value equal to a bound is returned unchanged.
Check:  npm run test:one -- "geom: clamp keeps values in range"
Expect: 1 pass, 0 fail
If stuck: The argument order is value, low, high; do not guess it.

### P005.04  Pin clamp behaviour with reversed bounds   [SOL] [T1]
Goal:   The result for a low bound above the high bound is written down as a test.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: clamp checks low first" in test/app/geom.test.ts. 2. Assert clamp of 5 with low 10 and high 0 gives 10. 3. Assert clamp of 20 with low 10 and high 0 gives 0. 4. Add a comment saying callers must pass low first.
Check:  npm run test:one -- "geom: clamp checks low first"
Expect: 1 pass, 0 fail
If stuck: This records current behaviour; do not change the function to reorder bounds.

### P005.05  Test angle difference at plus and minus pi   [SOL] [T1]
Goal:   The half turn gives a known sign from both sides.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: angleDiff at the half turn" in test/app/geom.test.ts. 2. Assert angleDiff of pi and 0 is pi. 3. Assert angleDiff of minus pi and 0 is minus pi. 4. Assert differences just past pi wrap to nearly minus pi.
Check:  npm run test:one -- "geom: angleDiff at the half turn"
Expect: 1 pass, 0 fail
If stuck: The loops use strict comparisons, so both ends of the range are possible results.

### P005.06  Test angle difference over many turns   [SOL] [T1]
Goal:   Any pair of angles gives a result between minus pi and pi.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: angleDiff stays in range" in test/app/geom.test.ts. 2. Loop over angles from minus 20 to 20 in small steps against a few others. 3. Assert each result lies within minus pi and pi. 4. Assert adding the result to the second angle points the same way as the first.
Check:  npm run test:one -- "geom: angleDiff stays in range"
Expect: 1 pass, 0 fail
If stuck: Compare directions using sine and cosine with a tolerance, not the raw numbers.

### P005.07  Test segment distance at and past the ends   [SOL] [T1]
Goal:   Points on, at and beyond the ends of a segment give the right distance.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: segDist at the ends" in test/app/geom.test.ts. 2. Assert a point on either end gives zero. 3. Assert a point beyond one end measures to that end. 4. Assert a slanted segment gives the right perpendicular distance.
Check:  npm run test:one -- "geom: segDist at the ends"
Expect: 1 pass, 0 fail
If stuck: Pick slanted numbers like 3, 4 and 5, so the expected answers are whole.

### P005.08  Test a segment with equal ends   [SOL] [T1]
Goal:   A segment of zero length behaves like a single point.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: segDist with a point segment" in test/app/geom.test.ts. 2. Use the same point for both ends. 3. Assert the distance to a 3, 4 offset is 5. 4. Assert the distance from the point itself is 0 and never NaN.
Check:  npm run test:one -- "geom: segDist with a point segment"
Expect: 1 pass, 0 fail
If stuck: The guard uses squared length, so a gap of 1e-9 still counts as a point.

### P005.09  Test distance symmetry   [SOL] [T1]
Goal:   Squared distance and distance do not depend on which point comes first.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: dist2 is symmetric" in test/app/geom.test.ts. 2. Compare dist2 of a, b with dist2 of b, a for twenty seeded pairs. 3. Assert dist of a, b equals dist of b, a, and a point is zero from itself. 4. Assert the distance from a point to itself is zero.
Check:  npm run test:one -- "geom: dist2 is symmetric"
Expect: 1 pass, 0 fail
If stuck: Make the pairs with rngNew and rndRange, never with Math.random.

### P005.10  Test the average of ten thousand draws   [SOL] [T1]
Goal:   Ten thousand draws from a fixed seed average within 0.01 of one half.
Read:   src/core/rng.ts
Change: test/app/rng.test.ts
Do:     1. Write the test "rng: mean is near one half" in test/app/rng.test.ts. 2. Draw 10000 numbers from seed 42 and compute the mean. 3. Assert the mean is between 0.49 and 0.51. 4. Assert every draw is at least 0 and below 1.
Check:  npm run test:one -- "rng: mean is near one half"
Expect: 1 pass, 0 fail
If stuck: Use a fixed seed, so the test can never fail by chance.

### P005.11  Test that rndInt never returns n   [SOL] [T1]
Goal:   Whole random numbers lie from zero to one below the limit, and all appear.
Read:   src/core/rng.ts
Change: test/app/rng.test.ts
Do:     1. Write the test "rng: rndInt stays below n" in test/app/rng.test.ts. 2. For n of 1, 2, 7 and 100 draw ten thousand values. 3. Assert each is a whole number from 0 to n minus 1. 4. Assert every possible value appears at least once.
Check:  npm run test:one -- "rng: rndInt stays below n"
Expect: 1 pass, 0 fail
If stuck: With n equal to 1 the only allowed result is zero.

### P005.12  Test that pick refuses an empty list   [SOL] [T1]
Goal:   Picking from an empty list throws, and from one item returns that item.
Read:   src/core/rng.ts
Change: test/app/rng.test.ts
Do:     1. Write the test "rng: pick throws on empty" in test/app/rng.test.ts. 2. Assert pick on an empty list throws an error mentioning empty. 3. Assert pick on a one item list returns that item. 4. Assert ten picks from three items only return those items.
Check:  npm run test:one -- "rng: pick throws on empty"
Expect: 1 pass, 0 fail
If stuck: Wrap the call in a function for assert.throws, or it runs too early.

### P005.13  Test the bounds of rndRange   [SOL] [T1]
Goal:   Ranged random numbers stay between the two ends, including odd ranges.
Read:   src/core/rng.ts
Change: test/app/rng.test.ts
Do:     1. Write the test "rng: rndRange stays in bounds" in test/app/rng.test.ts. 2. Draw a thousand values from minus 5 to 5 and assert the bounds. 3. Assert equal ends always return that value. 4. Assert reversed ends still give values between them.
Check:  npm run test:one -- "rng: rndRange stays in bounds"
Expect: 1 pass, 0 fail
If stuck: Reversed ends include the first end and exclude the second, so assert with both inclusive.

### P005.14  Add a function that rotates a vector   [ASTRA] [T1]
Goal:   geom.rotate turns a vector by an angle and keeps its length.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: src/core/geom.ts, test/app/geom.test.ts
Do:     1. Write the test "geom: rotate turns a quarter": 1,0 by half pi gives 0,1, and 3,4 keeps length 5. 2. Add rotate(a, angle) returning a new vector using cos and sin. 3. Do not change the input vector. 4. Run the type check after the test passes.
Check:  npm run test:one -- "geom: rotate turns"
Expect: 1 pass, 0 fail
If stuck: Screen y grows downward, so a positive angle looks clockwise on screen.

### P005.15  Test that rotation keeps length and undoes   [SOL] [T1]
Goal:   Rotating never changes length, and rotating back restores the vector.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: rotate keeps length" in test/app/geom.test.ts. 2. Rotate several vectors by twenty angles. 3. Assert the length stays within 1e-9. 4. Assert rotating by the angle and then its negative returns the start.
Check:  npm run test:one -- "geom: rotate keeps length"
Expect: 1 pass, 0 fail
If stuck: Rounding leaves tiny errors, so always compare with a tolerance.

### P005.16  Add a point in rectangle test   [ASTRA] [T1]
Goal:   geom.pointInRect says whether a point is inside a rectangle, edges included.
Read:   src/core/geom.ts, src/core/types.ts, test/app/geom.test.ts
Change: src/core/geom.ts, test/app/geom.test.ts
Do:     1. Write the test "geom: pointInRect inside and outside" with one point each way. 2. Add pointInRect(p, r) using x, y, w and h of the Rect type, with inclusive comparisons. 3. Return a boolean and create no new objects. 4. Do not replace the zone check in goals yet.
Check:  npm run test:one -- "geom: pointInRect inside"
Expect: 1 pass, 0 fail
If stuck: Rect stores width and height, so the far edge is x plus w.

### P005.17  Test rectangle edges and corners   [SOL] [T1]
Goal:   Points exactly on an edge or corner count as inside.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts
Do:     1. Write the test "geom: pointInRect counts edges" in test/app/geom.test.ts. 2. Assert all four corners are inside. 3. Assert a point on each edge is inside. 4. Assert a point one hundredth beyond each edge is outside.
Check:  npm run test:one -- "geom: pointInRect counts edges"
Expect: 1 pass, 0 fail
If stuck: If an edge fails, stop and report that pointInRect from P005.16 is not inclusive.

### P005.18  Use dist for the push out in movement   [ASTRA] [T3]
Goal:   All missions replay the same after the push out distance is tried with dist.
Read:   src/core/sim.ts, src/core/geom.ts
Change: src/core/sim.ts
Do:     1. In pushOut inside movePlayer, replace the square root line with a dist call. 2. Keep dx and dy, because the push direction still uses them. 3. Run the golden replay once. 4. If it differs, undo the change and record why in the pocket report.
Check:  npm run test:golden
Expect: every golden test passes, 0 fail
If stuck: Do not use norm here; it divides in another order and can change the last digits.

### P005.19  Use dist for the stick length   [ASTRA] [T3]
Goal:   All missions replay the same after the stick length is tried with dist.
Read:   src/core/sim.ts, src/core/geom.ts
Change: src/core/sim.ts
Do:     1. Replace the length line in movePlayer with dist from a zero point to the stick values. 2. Keep the scaling factor k exactly as it is. 3. Run the golden replay once. 4. If it differs, undo the change and record why in the pocket report.
Check:  npm run test:golden
Expect: every golden test passes, 0 fail
If stuck: Swapping the argument order is harmless because squaring removes the sign.

### P005.20  Document the basic helpers with examples   [SOL] [T5]
Goal:   Each of v, dist2, dist and clamp has a doc comment with a one-line example.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: src/core/geom.ts
Do:     1. Add or extend the /** */ comment above v, dist2, dist and clamp, one line of purpose each. 2. Give examples: v(1, 2) is x 1 y 2, and dist2 of 0,0 to 3,4 is 25. 3. Add dist gives 5 for those points and clamp(12, 0, 10) is 10. 4. Change comments only, never the code.
Check:  LOOK: run npm run typecheck, then open src/core/geom.ts; v, dist2, dist and clamp each have a doc comment with an example.
Expect: Exit code 0 and an example above every named helper.
If stuck: One line comments before an arrow constant still count as doc comments.

### P005.21  Document the angle helpers with examples   [SOL] [T5]
Goal:   Each of lerp, angleTo, norm and angleDiff has a doc comment with a one-line example.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: src/core/geom.ts
Do:     1. Add or extend the /** */ comment above lerp, angleTo, norm and angleDiff, one line of purpose each. 2. Give examples: lerp(0, 10, 0.5) is 5, and angleTo from 0,0 to 0,1 is half pi. 3. Add norm(3, 4) is 0.6, 0.8 and angleDiff(0.5, 0.2) is 0.3. 4. Change comments only, never the code.
Check:  LOOK: run npm run typecheck, then open src/core/geom.ts; lerp, angleTo, norm and angleDiff each have a doc comment with an example.
Expect: Exit code 0 and an example above every named helper.
If stuck: angleDiff returns first minus second, so keep the order right in the example.

### P005.22  Document the shape helpers with examples   [SOL] [T5]
Goal:   Each of segDist, rotate, pointInRect and must has a doc comment with a one-line example.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: src/core/geom.ts
Do:     1. Add or extend the /** */ comment above segDist, rotate, pointInRect and must, one line of purpose each. 2. Give examples: segDist of 5,3 to the segment from 0,0 to 10,0 is 3. 3. Add rotate of 1,0 by half pi is about 0,1 and must(5, "x") returns 5. 4. Change comments only, never the code.
Check:  LOOK: run npm run typecheck, then open src/core/geom.ts; segDist, rotate, pointInRect and must each have a doc comment with an example.
Expect: Exit code 0 and an example above every named helper.
If stuck: Say in the pointInRect comment that edges count as inside.

### P005.23  Document the random helpers with examples   [SOL] [T5]
Goal:   Each of rngNew, rnd, rndRange, rndInt and pick has a doc comment with a one-line example.
Read:   src/core/rng.ts
Change: src/core/rng.ts
Do:     1. Add or extend the /** */ comment above rngNew, rnd, rndRange, rndInt and pick, one line of purpose each. 2. Give examples such as rndInt(r, 3) is 0, 1 or 2. 3. Say that each draw changes the state held in r. 4. Change comments only, never the code.
Check:  LOOK: run npm run typecheck, then open src/core/rng.ts; rngNew, rnd, rndRange, rndInt and pick each have a doc comment with an example.
Expect: Exit code 0 and an example above every named helper.
If stuck: Do not quote exact random values in comments unless a test proves them.

### P005.24  Prove the written examples are true   [SOL] [T1]
Goal:   A test runs every exact example from the geometry comments and gets the stated value.
Read:   src/core/geom.ts, test/app/geom.test.ts
Change: test/app/geom.test.ts, src/core/geom.ts
Do:     1. Write the test "geom: doc examples are true" in test/app/geom.test.ts. 2. Copy each exact example from the comments into one assertion. 3. Include one lerp and one angleTo case, which have no other test. 4. Use a tolerance of 1e-9 for angles and normalised values.
Check:  npm run test:one -- "geom: doc examples"
Expect: 1 pass, 0 fail
If stuck: If an assertion fails, the comment is wrong: fix the comment in geom.ts, never the function.

### P005.25  Phase gate: confirm phase 5 is complete   [SOL] [T2]
Goal:   Every success line in the phase 5 spec points at code or a test, and tasks.md says Converged.
Read:   specs/P005/spec.md, specs/P005/tasks.md, docs/TESTING.md
Change: specs/P005/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test that meets each line. 2. Append each piece of missing work as a new line at the end of tasks.md, never editing earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Which may print nothing after commits, so also pass it the files this phase changed, taken from the git log.

## Phase evidence

- `test/app/geom.test.ts` covers zero and large vectors, clamp limits, wrapped angles, segment ends, coincident endpoints, seeded distance symmetry, rotation and inclusive rectangle edges. The documentation test runs all twelve exact examples.
- `test/app/rng.test.ts` checks 10,000 unit draws, the mean bound of 0.49 to 0.51, integer coverage, empty selection and ranged draws.
- All 20 golden mission replays passed independently after each movement change in P005.18 and P005.19. The fixture stayed unchanged. No speedup is inferred from equivalent results.
