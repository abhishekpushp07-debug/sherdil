# P011 The game loop

## Why
The game must run at the same speed on every phone, whatever its screen refresh rate. It must also stop when the player looks away, so nobody dies while answering a call.

## Stories
1. As a player, I get the same battle speed on a slow or fast screen so that the game is fair.
2. As a player, leaving the app freezes the battle so that I lose nothing while away.
3. As the builder, I can slow, speed and measure the game so that I find problems quickly.

## Success
- One second of play runs 30 rule ticks at 30, 60 and 144 frames a second.
- A two second freeze advances the battle by at most a tenth of a second.
- Returning after a pause continues the battle from the same moment.
- The prototype looks, sounds and plays as it did before.

## Not in this phase
- Do not change the rules of the game.
- Do not add render interpolation or a pause menu.
