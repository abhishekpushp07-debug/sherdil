# P083 Record board screen

## Why
The record board lets the player compare their best runs with others. It still shows the last list and their own numbers when there is no network.

## Stories
1. As a player, I see rank, name and value for each kind of board, with my own row pinned, so that I know where I stand.
2. As a player, I see the last list with its time when offline so that the screen is never blank without reason.
3. As a player, I choose a clean name of 3 to 16 characters so that others know me.

## Success
- All four kinds of board can be opened and each mission board picked.
- With the network off, a board seen before shows its rows and fetch time.
- The player's own row stays visible while the list scrolls.
- Names that are too short, too long or listed as bad are refused.

## Not in this phase
- Sending scores to the server; that is phase 87.
- Pull-to-refresh, friends lists or chat.
