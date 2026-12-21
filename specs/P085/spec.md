# P085 Server: quiet sign-in

## Why
Every phone gets a silent identity so later phases can keep a cloud copy and post scores. The player does nothing, gives nothing personal and can erase it.

## Stories
1. As a player, I am signed in quietly without forms or waiting so that playing is never interrupted.
2. As a player, I can play forever without a network so that the server is never required.
3. As a player, I can delete my server data from settings so that I stay in control.

## Success
- The first online launch creates exactly one identity and one player row.
- With no network the game behaves the same and shows no error.
- No email, phone number or device id is sent.
- Delete my data removes the player's rows and they are not recreated.

## Not in this phase
- Login screens, email or social accounts.
- Cloud save, score posting or server daily claims.
