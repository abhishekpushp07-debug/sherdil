---
name: cheap-tests
description: Use before running any test or build command: picks the cheapest check that is enough.
---

# cheap-tests

1. Run `npm run which`.
2. Run exactly the lines it prints, top to bottom, stopping at the first failure.
3. If the pocket's Check names one test, run only `npm run test:one -- "<name>"` until the phase gate.
4. Never run `test:golden` or `sim` unless a file under `src/core` changed or the Check says so.
5. Report the command and its last lines, not the whole output.
