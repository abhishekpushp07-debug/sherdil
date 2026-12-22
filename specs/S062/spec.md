# S062 Zinda duniya

## Why
A still world feels like a test level. Birds, smoke, gossiping sentries and far thunder make the valley feel alive and give the player things to read and use.

## Stories
1. As a player, I see the valley move even when I stand still, so it feels like a real place.
2. As a player, I watch two sentries gossip, so I can slip behind them.
3. As a player, my shot sends birds up, so I feel the world noticed.

## Success
- Meadow, camp and snow scenes move for 30 s of standing still.
- Helicopter, ridge flashes, convoy and patrol appear on their bearings by seed, without player action.
- A shot within 60 m lifts the birds; a blast swings lamps.
- A crouched soldier passes behind a chatting pair unseen.
- Ambient costs at most 1 ms a frame and calms under reduce motion.

## Not in this phase
- No weather or time-of-day changes: phase 60 owns them.
- No new enemy senses or states.
- No civilians or animals that can be hurt.

## Scorecard criteria this phase delivers
I7.1, I7.2, I7.3, I7.4 (text in docs/v2/SCORECARD.md)
