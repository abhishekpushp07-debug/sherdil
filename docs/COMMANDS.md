# Development commands

Run `npm run <script>` from the project root. Use `npm test` for the fast suite. Timings come from [the workspace baseline](BASELINE.md). Arguments follow `--`.

| Script | What it does | Seconds | When to run |
| --- | --- | ---: | --- |
| `typecheck` | Check TypeScript without writing output | 0.69 | After editing TypeScript contracts |
| `check` | Check TypeScript and scan sources for convention violations | 1.57 | After changing a source file |
| `test` | Run core, rules and top-level app tests | 6.78 | For a phase check or a change shared across suites |
| `test:one` | Run real tests matching a name, failing on an empty match | not measured | For a focused edit, e.g. `-- "rng: same seed"` |
| `test:app` | Run all app suites including subfolders | not measured | When several app modules change together |
| `test:core2` | Run all core2 tests including subfolders | not measured | After changes shared across core2 tests |
| `test:golden` | Compare all 20 mission replays to recorded fingerprints | 14.11 | After rule changes |
| `test:all` | Run all suites under test, including tools and slow golden replays | not measured | For comprehensive regression checks |
| `validate` | Check game tables, translations, exclusions and eight design files | not measured | After changing data or design files |
| `validate2` | Check design2 table IDs, references and numeric ranges | not measured | After changing design2 tables |
| `score` | Check [score entries](v2/SCORE.md) and report the guide count by group. This command checks formatting only, so recorded claims and inferred baselines do not increase verified coverage. | not measured | After updating score evidence |
| `see` | Save a scene to `out/see/<scene>.png` using local Chrome | not measured | `-- card --seed 1999 --tick 90 --size 1280x720` (defaults shown, set `CHROME` to choose the browser) |
| `watch` | Record a scene to `out/watch/<scene>.mp4` at 30 fps with local Chrome and ffmpeg | not measured | `-- mission1 4 --seed 1999 --size 720x1280` |
| `hear` | Render a cue in local Chrome as a 48 kHz mono WAV in `out/hear/` and report its duration and peak. Music previews last eight seconds. | not measured | After an audio change, e.g. `-- music:chowki` |
| `which` | Select relevant checks for a set of paths or the working tree | not measured | To identify affected suites before checking |
| `sim` | Run scripted pilots over missions and seeds | not measured | When changing balance, e.g. `-- all 10` |
| `play2` | Run a registered core2 scenario over one seed or an inclusive range of up to 10,000 seeds | not measured | `-- range` uses seed 1, up to 36,000 ticks and the `main` bot. Use `-- range 1-3 --ticks 300` for an explicit range and tick limit. |
| `golden2` | Compare three 900-tick range replays against `test/golden2.json` | 0.34 | After an intentional rule change, run `UPDATE_GOLDEN=1 npm run golden2` once in its last pocket, then verify with `npm run golden2` |
| `sweep` | Compare all 20 missions with the saved [balance table](BALANCE.md) using two pilots | 148.5–307.9 | Manually at a balance gate or before release |
| `bench:all` | Run five timing cases and a fixed crowd in sequence | not measured | Before deciding on crowd optimizations |
| `bench` | Time playing steps after warm-up and report peak enemies and shots | not measured | When measuring rules performance, e.g. `-- 1 30` |
| `bench2` | Warm up the core2 crowd for 300 ticks, then time 3,000 ticks and require a p99 below 4 ms | not measured | When checking the core2 step budget |
| `build` | Bundle the offline game into out/sherdil.html and its legacy alias | 0.50 | To try a browser change or package the game |
| `test:server` | Test the schema and access rules in memory | 14.50 | After a database change |
| `gate` | Run the checks selected for the phase and verify its checklist | not measured | At the end of a phase |

## Tools

| Command | Use |
| --- | --- |
| `node tools/no-assets.ts [folders...]` | Check src and design by default, print each raster, sound or font file and exit 1 if any are found. |
| `node tools/constitution-check.ts [folder]` | Scan TypeScript under src or the specified folder for code conventions and core isolation. |
| `node tools/tick.ts P002.13 [specs folder]` | Mark the next task after its check succeeds. Refuse unknown, skipped or repeated IDs. |
| `node tools/phase-report.ts P002` | Show task IDs by status, then count the checks specified for completed work. |
| `node tools/spec-lint.ts` | Validate the required files and card format across all 100 phases. |
| `node tools/unused-exports.ts` | List the TypeScript exports that other project files do not import. |
