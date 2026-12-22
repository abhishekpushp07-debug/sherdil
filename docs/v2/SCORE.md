# Scorecard evidence
## The guide inferred these entries. They have no independent verification.
- B5.2 | baseline (inferred, 22 Dec 2026)
- B7.1 | baseline (inferred, 22 Dec 2026)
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

## Verified by a local test

- I10.4 | test "soak: an hour of random input never breaks the world". `npm run test:one -- "soak: an hour of random input never breaks the world"` passed. On `range`, 108,000 ticks at 30 Hz covered one simulated hour across multiple seeds, with 3,600 scheduled validity checks. [Test source](../../test/core2/soak.test.ts)
