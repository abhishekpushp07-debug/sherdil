# P014 The screen system

## Why
The game has many menu screens. Drawing them all from one list with one routine keeps them consistent, cheap to build and easy for the owner to change.

## Stories
1. As a player, every button reacts when pressed and does one clear thing.
2. As a player, long words stay inside their boxes so that screens are readable.
3. As the owner, I can move or add an element by editing the list, not the code.

## Success
- Every screen in the design list can be shown from the list alone.
- A press inside a button is recognised and a press outside is not.
- Going back never leaves an empty screen.
- No label spills outside its box.
- Screen changes fade briefly and ignore presses while fading.

## Not in this phase
- Do not build the real content or actions of any screen.
- Do not add new screens or redesign the layouts.
