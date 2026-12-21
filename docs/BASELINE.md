# Sherdil development baseline

Measured on 2026-12-21 with Node.js v24.22.3 in the Linux cloud workspace. Each duration is elapsed wall time from `time -p`.

| Command | Seconds | Result |
| --- | ---: | --- |
| `npm run typecheck` | 0.69 | pass |
| `npm test` | 6.78 | pass, 153 tests |
| `npm run test:golden` | 14.11 | pass, 20 mission fingerprints |
| `npm run test:server` | 14.50 | pass, 5 tests |
| `npm run build` | 0.50 | pass, 1436 KB |

The test database runs in memory without a network connection or an account.

Chromium drew the opening tribute from the legacy path `out/sher-choti.html` over local HTTP. The offline file is byte-identical to `out/sherdil.html`.

AGENTS.md preloaded **no** on 2026-12-21. The session began in `/workspace` and the nested repository rules required a manual read.

Skills verified by `node tools/skills-check.ts` are cheap-tests, izzat-check, lean-context and pocket-runner.
