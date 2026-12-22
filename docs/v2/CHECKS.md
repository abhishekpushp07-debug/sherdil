# How a pocket is checked

Every pocket ends with one check. Plan 2 uses the builder's eyes and ears as well as tests.

| Check | What the builder does | Passes when |
|---|---|---|
| `npm run test:one -- "name"` | runs the one named test | 1 pass, 0 fail |
| `npm run <script>` or `node tools/<tool>.ts` | runs it | the output the card states |
| `SEE: <command>; <criteria>` | runs the command (usually `npm run see -- <scene>`), opens the picture it wrote, and judges every criterion | every criterion is true in the picture; say which pixels or objects show it |
| `WATCH: <command>; <criteria>` | runs the command (usually `npm run watch -- <scenario> <seconds>`), watches the clip and its contact sheet | every criterion happens in the clip; give the second it happens |
| `HEAR: <command>; <criteria>` | runs the command (usually `npm run hear -- <cue>`) and listens to the file | every criterion is audible |
| `YOU: ...` | stops and tells the owner, in Hinglish, exactly what to do and what to paste back | the owner has answered |
| `npm run gate` | pocket 25 only | GATE PASSED |

A WATCH clip has no sound: its criteria are about what is seen. Sound is judged by HEAR. Scenes for SEE and scenarios for WATCH are entries in `src/web/scenes.ts`; cues for HEAR are entries in `src/web/cues.ts` (both are registers, see AGENTS.md).

For SEE, WATCH and HEAR: if a criterion fails, fix and capture again. Never tick a pocket on a capture that was not looked at after the last change. Keep the capture under `out/`; write one line in the phase's `evidence.md`: the command, the file, what was seen.

## Physical Android checks

Apply the [₹15,000 phone contract](PHONE.md) at the first integrated Sherdil 2 firefight and again on the heaviest scene before S022 signoff. Review the physical traces, controls and restart tests separately from player feedback. A passing build, automated check, SEE or WATCH leaves phone proof pending.

## Modes
`MAX`: GPT-6.3 Astra at its highest reasoning effort; use persistent mode for a whole phase when the phase is mostly MAX. `STD`: any capable model at normal effort. `YOU`: the owner.
