# P100 Release

## Why
The game reaches real players in careful steps: a signed build, a few testers, a closed test, then the public. Each step is recorded so a fault can be caught and undone early.

## Stories
1. As the owner, I want to keep the signing key myself so that only I can publish updates.
2. As a tester, I want the build to install and keep my save so that my report is about the game.
3. As a player, I want a release that does not crash or show developer numbers.

## Success
- A signed bundle built from a recorded commit passes every release gate.
- No key or password is in the repository or its history.
- Internal and closed tests are done before production.
- The first update reaches 10 percent first and is watched for 48 hours.
- The released commit is tagged and the next three updates are written down.

## Not in this phase
- No marketing campaign or paid ads for the game.
- No new features between the first test and production.
