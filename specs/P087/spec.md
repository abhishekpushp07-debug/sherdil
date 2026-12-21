# P087 Server: record boards

## Why
Players see how they stand against others, and a score earned without network is not lost. Boards stay quick because a recent list is reused.

## Stories
1. As a player, my winning run reaches the right board so that I can compare myself.
2. As a player offline, my score waits and goes later so that effort is not lost.
3. As a player, I see the top 50 and my own place quickly so that the board is worth opening.

## Success
- Every mission sends to the board that fits its goal, and Endless reaches both boards.
- At most 20 scores wait offline and refused ones are removed.
- A board shows 50 rows and the own place.
- Reopening a board within 5 minutes makes no new request.
- The real project uses the board index for reads.

## Not in this phase
- Do not build a tie-break by kills on the stars board.
- Do not add friends, chat or prizes.
