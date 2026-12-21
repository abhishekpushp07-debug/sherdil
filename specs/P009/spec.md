# P009 Replay

## Why
A run that can be played again turns a vague complaint into something the builder can watch and fix. It also lets the lose screen give a tip later, at almost no storage cost.

## Stories
1. As a builder, I want to replay a run exactly so that a reported bug can be reproduced cheaply.
2. As a player, I want my last run remembered so that the lose screen can later give a useful tip.
3. As the owner, I want replays to be tiny so that they cost nothing to keep or send.

## Success
- A recorded run plays back to exactly the same end state on missions 1, 6 and 10.
- A five minute run is stored in under 20 kB.
- A run can be saved to a file and played back with one command.
- A broken replay is refused with a plain reason.

## Not in this phase
- Do not show replays on screen.
- Do not send or upload replays anywhere.
- Do not write the lose-screen tip itself.
