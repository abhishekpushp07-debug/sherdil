# Which model does what, and how to keep the bill small

## Tags
| Tag | Who | Typical work |
|---|---|---|
| `SOL` | the cheaper model | screens from the JSON list, strings, sound recipes, tests from a table, data entry, renames, documents |
| `ASTRA` | GPT-6.3 Astra | anything that changes the rules, performance work, save merging, the database and its security, replay, ads and store plumbing, debugging a failed gate |
| `YOU` | the owner | accounts, fees, keys, playing on a phone, the lawyer, approvals, publish |

## Rules for spending
1. Start every pocket on its tag's model. Move a `SOL` pocket up to Astra only after it has failed its Check twice.
2. Do not use the highest reasoning setting for a `SOL` pocket. Use it for `ASTRA` pockets marked hard in their block.
3. Persistent mode is for a run of pockets of the same shape inside one phase (for example the 25 pockets of one mission). It is never left running across a phase gate.
4. One phase per session. A fresh session starts with a clean, small context; a long one pays for its own history on every step.
5. The agent never reads the two PDFs. Everything it needs is in `specs/`, `docs/` and `design/`, in small files.
6. Slow checks run only when a pocket's Check line says so.
7. If the same Check fails three times, stop. A fourth try costs more than the owner's two minutes to look.
8. At the end of each phase report: pockets done, pockets blocked, checks run, and anything that looked wasteful.
