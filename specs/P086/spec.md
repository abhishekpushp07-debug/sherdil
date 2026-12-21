# P086 Server: cloud save

## Why
A player who changes or resets the phone keeps stars, coins, medals and bought items. The phone save stays the truth, so the game never waits for the server.

## Stories
1. As a player, I get my progress back on a new phone so that I do not start again.
2. As a player with two phones, I keep the best of both so that nothing I earned disappears.
3. As a player on a bad network, I never wait for saving so that play is not interrupted.

## Success
- A change made on one phone appears after launch on a second phone with the same identity.
- Merging never lowers stars, coins or totals and never removes an item or medal.
- One refused upload causes at most one retry.
- The largest possible save is under 60 kB.
- With the network off the game starts and saves as before.

## Not in this phase
- Do not add a sign-in screen or account linking.
- Do not change the server schema.
