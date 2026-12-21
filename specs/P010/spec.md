# P010 Platform seams

## Why
Saving, vibration, ads, the server and the clock behave differently on each phone. Putting them behind small doors lets the whole game run and be tested on a computer, with fakes, before any account or fee exists.

## Stories
1. As a player, I want my progress kept even when the browser limits saving so that the game never crashes.
2. As the owner, I want fake ads and a fake server so that I can build everything before opening accounts.
3. As a builder, I want phone access in one folder so that I can find and test it cheaply.

## Success
- Every phone feature has a stand-in that works on a computer.
- Saved stars survive a reload in the browser.
- The house check fails if other code touches the phone directly.
- The date for daily rewards follows India time on any phone setting.

## Not in this phase
- Do not add real ads, real server calls or any account.
- Do not add the Android versions.
- Do not add any package.
