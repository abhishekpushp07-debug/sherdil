# Sherdil 2.0: the design, for the builder

Plan 2 turns the survivor-arena into a single-player tactical shooter with a story campaign (Kahani) and a single-player royale (Akela Sher).
These files are the design. The tables in `design2/*.json` hold the same numbers for code. Where a file and a table disagree, the table wins; where the table and `src/core2/data` disagree after tuning, the code wins and `docs/v2/BALANCE.md` says why.

| File | What |
|---|---|
| README.md | this index of design documents and tables |
| PLAN2.md | the 100 phases, the takeover from the old plan, the rules of work |
| SCORECARD.md | 90 factors x 4 criteria: what "80+" means |
| SCORE.md | scorecard status and evidence entries |
| CHECKS.md | the check kinds: test, SEE, WATCH, HEAR, YOU |
| FILEPLAN.md | which phase creates which file |
| ORDER.md | the order of systems within a simulation tick |
| ACCURACY.md | the one rule for hit chance and auto-fire |
| WEAPONS.md, weapon-*.md | 12 weapons |
| GEAR.md | ammunition types, attachments, throwables, gear, medicine, the soldier |
| SENSES.md | how enemies see and hear |
| VIEW.md | the turning camera, the stick, zoom, sight limits, edge markers, fair entry |
| REVIEW.md | what three independent reviews of this plan found; expect to repair about one card in five |
| ENEMIES.md, enemy-*.md, BOSSES.md | 12 archetypes and 5 bosses |
| MISSIONS.md, mission-NN.md | the 20 operations |
| FILM_INTRO.md, FILMS.md | the 90-second opening; act films and endings |
| PEOPLE.md | the characters |
| ROYALE.md | Akela Sher |
| PROGRESS.md | ranks, skills, modes |
| SCREENS.md | landscape, open Fold, upright |
| ECONOMY.md | ammunition and danger numbers from the design model |
| IZZAT2.md | what the game never does |
| SLICE_FORM.md | the owner's feedback questions after the first playable mission |
| design2/ammo.json, design2/attachments.json, design2/gear.json, design2/player.json, design2/throwables.json, design2/weapons.json | soldier and loadout tables |
| design2/bosses.json, design2/cover.json, design2/enemies.json, design2/senses.json, design2/view.json, design2/weather.json | enemies, cover, perception, camera and weather tables |
| design2/difficulty.json, design2/films.json, design2/missions.json, design2/people.json | campaign difficulty, films, missions and characters |
| design2/economy.json, design2/items.json, design2/loot.json, design2/progress.json, design2/royale.json | economy, items, loot, progression and Akela Sher |
| design2/scorecard.json, design2/screens.json | scorecard criteria and screen layouts |
