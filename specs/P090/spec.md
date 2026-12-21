# P090 Android: the shell

## Why
The browser game becomes a real Android app that installs on a phone and meets the current Play Store rules. The icon and splash are drawn by code, so no picture files are kept.

## Stories
1. As a player, I install the game and it opens full of the same content as the browser version.
2. As the owner, I build an installable file with one command so that I can try each change.
3. As the owner, the app meets Play requirements so that an upload is not refused.

## Success
- The game installs and mission 1 plays on a real phone.
- The app shows the name Sher Choti and its own icon and splash.
- The app targets the Android level Play requires and passes the 16 kB check.
- No PNG file is stored in the repository.

## Not in this phase
- Do not sign or upload a release build.
- Do not add plugins for back key, vibration, storage or ads.
