# P089 Server: a few events

## Why
The owner learns which missions and steps lose players. Only fifteen fixed events are sent, with no names, no typed text and nothing optional from children.

## Stories
1. As the owner, I see where players stop so that I can fix that step.
2. As a player under 18, nothing optional about me is sent so that my privacy is kept.
3. As a player, events never slow or block the game so that play stays smooth.

## Success
- Exactly fifteen event types exist and none can carry typed text.
- Events go out within 60 seconds or at mission end, with at most 200 waiting.
- A player under 18 or of unknown age sends only error events.
- Every query in the owner sheet runs on the real table design.

## Not in this phase
- Do not add a third-party analytics library.
- Do not keep events across app restarts.
- Do not build a dashboard.
