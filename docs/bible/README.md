# The Game Bible, for the builder

Book 1 (the Game Bible PDF) is written for the owner. These files hold the same facts, one small file per weapon, enemy and mission, so that a pocket can name exactly one of them in its Read line. They are generated from the same data as the book. Numbers also live in `design/data.json`; where the two disagree, `src/core/data/` is the truth.

- `weapon-<id>.md`: feel, rule, look, sound, levels, seconds to kill, tuning range
- `enemy-<kind>.md`: look, behaviour, counter, health by mission and minute
- `mission-NN.md`: story, stars, coins, reward, reference run, playtest form, tuning knobs

These files record the design as first written. After a mission has been tuned, `src/core/data/` is the truth and `docs/asbuilt/` records what changed.
