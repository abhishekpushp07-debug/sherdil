# Scorecard evidence
## The guide inferred these entries. They have no independent verification.
- B5.2 | baseline (inferred, 22 Dec 2026)
- F4.1 | baseline (inferred, 22 Dec 2026)
- F10.3 | baseline (inferred, 22 Dec 2026)
- G4.4 | baseline (inferred, 22 Dec 2026)
- G8.3 | baseline (inferred, 22 Dec 2026)
- G9.4 | baseline (inferred, 22 Dec 2026)
- H4.2 | baseline (inferred, 22 Dec 2026)
- H4.3 | baseline (inferred, 22 Dec 2026)
- H6.1 | baseline (inferred, 22 Dec 2026)
- H7.1 | baseline (inferred, 22 Dec 2026)
- H7.4 | baseline (inferred, 22 Dec 2026)
- H8.3 | baseline (inferred, 22 Dec 2026)
- H8.4 | baseline (inferred, 22 Dec 2026)
- H10.2 | baseline (inferred, 22 Dec 2026)
- I5.4 | baseline (inferred, 22 Dec 2026)
- I7.1 | baseline (inferred, 22 Dec 2026)
- I9.4 | baseline (inferred, 22 Dec 2026)
- I10.2 | baseline (inferred, 22 Dec 2026)

## Verified locally

- I10.4 | test "soak: an hour of random input never breaks the world". `npm run test:one -- "soak: an hour of random input never breaks the world"` passed. On `range`, 108,000 ticks at 30 Hz covered one simulated hour across multiple seeds, with 3,600 scheduled validity checks. [Test source](../../test/core2/soak.test.ts)
- C3.3 | The stance tests confirmed eight ticks for the 0.25 s crouch design, rounded up to 8/30 s at 30 Hz, and eighteen ticks for 0.6 s prone changes. `npm run watch -- stance 5` generated the 150-frame `out/watch/stance.mp4` reviewed in S003.22. [Movement tests](../../test/core2/move.test.ts) · [WATCH evidence](../../specs/S003/evidence.md)

- B7.1 | `vision: weather sets the range` checks design parity and the effect of all six weather multipliers on soldier and foe sight ranges, including clear, fog, night, and blizzard. [Vision tests](../../test/core2/vision.test.ts)
- C3.4 | Sight tests show that low cover conceals a crouched soldier and high cover conceals a standing soldier. The hide bot walks into cover and remains unseen by two live foes. [Sight tests](../../test/core2/los.test.ts) · [Bot test](../../test/core2/bot.test.ts)
- E1.1 | The 15-kind cover parity test checks authored heights and materials against the runtime table, including low and high objects. [Cover tests](../../test/core2/cover.test.ts) · [Runtime table](../../src/core2/data/index.ts)

## S003 partial evidence

### B6.1 · Sprint and refill are tested in the live simulation, and roll and climb costs are tested with action fixtures. Playable roll and climb movement is pending. [Stamina tests](../../test/core2/stamina.test.ts)

### B6.2 · Exhaustion blocks live sprint for 45 ticks and the roll eligibility check rejects a locked soldier. Playable rolling still needs to use that check. [Stamina tests](../../test/core2/stamina.test.ts)

### B6.3 · Applying heavy and overload flags raises all three stamina costs in tests. Equipment still needs to supply those flags. [Stamina tests](../../test/core2/stamina.test.ts)

### C3.1 · Stance speeds and footstep radii are exercised in the simulation. The distinct visibility and accuracy values are tested as data and still need to be applied by those systems. [Movement tests](../../test/core2/move.test.ts)

## S004 partial evidence

### D8.3 · `bulletPath` stops every designed round and the maximum test penetration class at stone and sandbags. Live firing still needs to call this path. [Bullet path tests](../../test/core2/los.test.ts)

### E8.1 · The tested height factor returns 1.15 for a ground advantage of at least 3 m. Live shooting accuracy and range still need to apply it. [Height factor test](../../test/core2/vision.test.ts)
