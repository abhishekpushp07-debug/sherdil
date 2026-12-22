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

- C3.1 | Standing, crouching and going prone change movement speed, footstep noise, spotting range and shot accuracy. The tests exercise all three stances in the respective systems. [Movement tests](../../test/core2/move.test.ts) · [Vision tests](../../test/core2/vision.test.ts) · [Aim tests](../../test/core2/aim.test.ts)
- D7.1 | The live shot resolver uses the tested hit-chance formula. The tests cover range, stance, movement, bloom, target exposure and the clamp, including out-of-range and hidden targets. [Accuracy rule](ACCURACY.md) · [Aim tests](../../test/core2/aim.test.ts) · [Shot tests](../../test/core2/fire.test.ts)
- D7.2 | Aim tests compare still, walking, running and all three stances. Live firing tests verify that slowing down raises the chance above threshold and that sprinting prevents shots. [Aim tests](../../test/core2/aim.test.ts) · [Shot tests](../../test/core2/fire.test.ts)
- D7.3 | Sustained fire grows bloom up to the cap. Pausing starts recovery after the delay, with the same behavior during live hold-fire. [Bloom and firing tests](../../test/core2/fire.test.ts)
- D8.3 | The shared live shot resolver uses `bulletPath`, which stops every designed round and test class 4 at stone or sandbags. A fired round intersecting stone resolves as a miss at the first blocking contact. [Bullet path tests](../../test/core2/los.test.ts) · [Shot tests](../../test/core2/fire.test.ts)
- D10.1 | Live steps confirm that an eligible target is fired on once settling completes and hit chance meets the weapon threshold. Hidden and out-of-sight targets receive no automatic shots. [Automatic firing tests](../../test/core2/fire.test.ts)
- E8.1 | A ground advantage of at least 3 m applies 1.15 to base accuracy and to the weapon range curve, including the cutoff used by live hit chance. Target acquisition retains the separate sight limit. [Height test](../../test/core2/vision.test.ts) · [Aim tests](../../test/core2/aim.test.ts)
- E10.1 | Automatic targeting follows the documented aiming, distance-band and exposure priorities, retains eligible targets, and resolves ties by ID. The tested selector runs in the live aim stage. [Target rule](ACCURACY.md#target-rule) · [Aim tests](../../test/core2/aim.test.ts)

## S003 partial evidence

### B6.1 · Sprint and refill are tested in the live simulation, and roll and climb costs are tested with action fixtures. Playable roll and climb movement is pending. [Stamina tests](../../test/core2/stamina.test.ts)

### B6.2 · Exhaustion blocks live sprint for 45 ticks and the roll eligibility check rejects a locked soldier. Playable rolling still needs to use that check. [Stamina tests](../../test/core2/stamina.test.ts)

### B6.3 · Applying heavy and overload flags raises all three stamina costs in tests. Equipment still needs to supply those flags. [Stamina tests](../../test/core2/stamina.test.ts)

## S005 partial evidence

### D10.2 · The simulation holds fire for 120 live ticks with a tapped, visible target and fires on release. The player-facing toggle is pending. [Hold-fire test](../../test/core2/fire.test.ts)

### D10.3 · Live tap inputs override automatic targeting until the foe dies, surrenders or stays hidden for two seconds. Screen-space tapping is pending. [Tap targeting test](../../test/core2/aim.test.ts)

### D10.4 · Available modes, live mode switching, shot counts and bloom are tested. Ammunition consumption is pending. [Mode data tests](../../test/core2/weapons-data.test.ts) · [Firing tests](../../test/core2/fire.test.ts)
