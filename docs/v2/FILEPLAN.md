# Which phase creates which file

Use these paths. A pocket may add files; it may not rename these.

| Phase | Files |
|---|---|
| S001 | `tools/validate2.ts`, `tools/score.ts`, `tools/see.ts`, `tools/watch.ts`, `tools/hear.ts`, `docs/v2/SCORE.md` |
| S002 | `src/core2/types.ts`, `src/core2/world.ts`, `src/core2/step.ts`, `src/core2/scenario.ts`, `src/core2/bot2.ts`, `src/core2/fingerprint.ts`, `src/core2/data/index.ts`, `src/core2/scenarios/range.ts`, `tools/play2.ts`, `tools/bench2.ts`, `test/golden2.test.ts`, `docs/v2/ORDER.md` |
| S003 | `src/core2/move.ts`, `src/core2/stamina.ts` |
| S004 | `src/core2/los.ts`, `src/core2/cover.ts`, `src/core2/vision.ts` |
| S005 | `src/core2/aim.ts`, `src/core2/fire.ts`, `src/core2/data/weapons.ts`, `tools/range2.ts` |
| S006 | `src/core2/ammo.ts`, `src/core2/reload.ts`, `src/core2/slots.ts` |
| S007 | `src/core2/damage.ts` |
| S008 | `src/core2/items.ts`, `src/core2/inventory.ts`, `src/core2/scenarios/loot.ts` |
| S009 | `src/core2/takecover.ts`, `src/core2/roll.ts` |
| S010 | `src/app2/layout.ts`, `src/app2/upright.ts` |
| S011 | `src/core2/ai/senses.ts`, `src/core2/noise.ts`, `tools/arena.ts` |
| S012 | `src/core2/ai/states.ts`, `src/core2/ai/routine.ts`, `docs/v2/AI.md` |
| S013 | `src/core2/ai/combat.ts`, `src/core2/ai/nav.ts` |
| S014 | `src/core2/ai/flank.ts`, `src/core2/suppress.ts` |
| S015 | `src/core2/ai/squad.ts` |
| S016 | `src/core2/ai/morale.ts`, `src/core2/izzat.ts` |
| S017 | `src/core2/ai/director.ts`, `src/core2/ai/spawn.ts`, `src/core2/ai/lod.ts` |
| S018 | `src/render/field2/world.ts`, `src/render/field2/soldier.ts`, `src/render/field2/foes.ts`, `src/render/field2/cover.ts`, `src/render/field2/items.ts`, `src/render/field2/weapons.ts`, `src/render/field2/fx2.ts`, `src/web/play2.ts`, `src/app2/look.ts`, `src/render/field2/sky.ts` |
| S019 | `src/app2/hud2.ts`, `src/render/hud2.ts`, `src/app2/inventory.ts` |
| S020 | `src/app2/controls2.ts` |
| S021 | `src/core2/scenarios/chowki7.ts`, `src/core2/objectives.ts`, `src/app2/death.ts`, `src/app2/result2.ts` |
| S022 | `docs/v2/DECISIONS2.md` |
| S023 | `src/film/timeline.ts`, `src/film/player.ts`, `src/film/draw.ts`, `tools/film-check.ts` |
| S024 | `src/film/films/intro.ts` |
| S025 | `src/core2/melee.ts` |
| S026 | `src/audio/guns.ts` |
| S035 | `src/core2/launcher.ts`, `src/core2/blast.ts` |
| S036 | `src/core2/attach.ts` |
| S038 | `src/core2/throw.ts` |
| S039 | `src/core2/placed.ts` |
| S041 | `src/core2/shield.ts` |
| S042 | `src/core2/heal.ts`, `src/core2/downed.ts` |
| S043 | `src/core2/light.ts`, `src/core2/conceal.ts`, `src/core2/bodies.ts` |
| S044 | `src/core2/tools.ts` |
| S045 | `src/core2/containers.ts`, `src/core2/loot.ts`, `src/app2/lootcard.ts`, `tools/loot-sim.ts` |
| S046 | `src/core2/ai/barks.ts`, `src/app2/barks.ts` |
| S058 | `src/core2/people.ts`, `src/core2/allies.ts` |
| S059 | `src/core2/build.ts`, `src/core2/prefabs.ts`, `src/core2/zones.ts`, `tools/map-check.ts` |
| S060 | `src/core2/weather.ts`, `src/core2/cold.ts` |
| S061 | `src/core2/traps.ts`, `src/core2/hazards.ts`, `src/core2/mounted.ts` |
| S062 | `src/render/field2/ambient.ts`, `src/core2/far.ts` |
| S063 | `src/core2/checkpoint.ts`, `src/app2/brief2.ts` |
| S064 | `src/core2/boss.ts`, `src/core2/vehicle.ts` |
| S085 | `src/core2/royale/map.ts`, `src/core2/royale/chunks.ts`, `src/app2/bigmap.ts` |
| S086 | `src/core2/royale/landing.ts`, `src/core2/royale/populate.ts` |
| S087 | `src/core2/royale/storm.ts`, `src/core2/royale/shelling.ts`, `src/core2/royale/airdrop.ts` |
| S088 | `src/core2/royale/endgame.ts`, `src/core2/royale/daily.ts` |
| S089 | `src/film/films/acts.ts`, `src/film/films/endings.ts` |
| S090 | `src/core2/radio.ts`, `src/app2/journal2.ts` |
| S091 | `src/app2/rank.ts`, `src/app2/skills.ts` |
| S092 | `src/app2/mastery.ts`, `src/app2/shop2.ts`, `tools/econ-sim.ts` |
| S093 | `src/app2/medals2.ts`, `src/app2/tasks.ts`, `src/app2/stats.ts` |
| S094 | `src/core2/scenarios/morcha.ts`, `src/core2/scenarios/bootcamp.ts`, `src/app2/challenges.ts` |
| S095 | `src/audio/positional.ts`, `src/audio/music2.ts` |
| S096 | `src/render/field2/anim.ts`, `src/app2/win.ts` |
| S099 | `docs/v2/BALANCE.md` |

Generated phases add: gun phases `test/core2/weapons/<id>.test.ts`; enemy phases `src/core2/ai/kinds/<id>.ts` and `test/core2/foes/<id>.test.ts`; operation phases `src/core2/scenarios/opNN.ts`, `test/core2/ops/opNN.test.ts` and, for boss operations, `src/core2/bosses/<id>.ts`.

## Folders
- `src/core2/`: the new pure rules (metres, seconds). May import only from itself, `src/core/rng.ts` and `src/core/geom.ts`.
- `src/core2/ai/`: enemy minds. `src/core2/royale/`: Akela Sher. `src/core2/scenarios/`: maps and missions as data.
- `src/render/field2/`: draws a core2 world with the existing three.js field. `src/app2/`: new screens, HUD and controls. `src/film/`: the film player and films.
- `test/core2/`, `test/app2/`: their tests. `design2/`: tables. `docs/v2/`: this design.

## Commands Plan 2 adds
| Script | Made in | What |
|---|---|---|
| validate2 | S001 | checks design2 tables |
| score | S001 | criteria met out of 360, with evidence |
| see | S001 | a picture of a named scene |
| watch | S001 | a clip of a named scenario |
| hear | S001 | a sound or music cue as a file |
| test:core2 | S002 | all core2 tests |
| golden2 | S002 | core2 replays against recorded fingerprints |
| play2 | S002 | the test player runs a scenario |
| bench2 | S002 | core2 step time |
| arena | S011 | small AI test fights with printed numbers |
