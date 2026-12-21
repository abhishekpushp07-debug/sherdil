# Database

The game has two stores. The phone's own save is the truth and works with no network. The server adds four things: an identity, a copy of the save, record boards and a checked daily reward.

## On the phone
One JSON object under one key. See `docs/SAVE_FORMAT.md`.

## On the server (Supabase Postgres)
| Table | One row is | Who can read | Who can write |
|---|---|---|---|
| `players` | a player: id from the anonymous sign-in, name, language, year of birth | the player | the player (own row) |
| `saves` | his cloud save: version and the JSON | the player | only `save_put()` |
| `scores` | his best value on one board | everyone | only `submit_score()` |
| `mission_bounds` | what a real run can possibly score in each mission | everyone | the deploy script |
| `daily_claims` | one daily reward claimed | the player | only `claim_daily()` |
| `config` | a remote setting (ad frequency, event dates) | everyone | the owner, in the dashboard |
| `events` | one analytics event | nobody | the player (insert only) |

## The three functions
| Function | Does | Refuses when |
|---|---|---|
| `save_put(version, data)` | stores the save if `version` is the one on the server; returns the new version | the version is stale (returns minus the server's version so the app can merge and retry); the save is over 60 kB |
| `submit_score(board, mission, value)` | keeps the best value per player, board, mission and week | a time below the shortest possible; kills above what the waves can spawn; a time on a fixed-clock mission; an unknown board |
| `claim_daily()` | pays today's reward by the Indian calendar and returns the coins | already claimed today (returns 0) |

## Rules the schema follows
- Every table has row-level security switched on. A table with no write policy can only be written by a function.
- Policies compare with `(select auth.uid())`, which Postgres evaluates once per query, not once per row.
- Functions that write are `security definer` with an empty `search_path`, check `auth.uid()` themselves, and are granted only to signed-in users.
- Keys are `bigint generated always as identity`, except `players.id`, which is the sign-in's own uuid.
- Every foreign key has an index. Times are `timestamptz`. Names are lower case.
- The server never trusts the phone for a board: it only accepts what the mission could have produced.

## Merging a save
When `save_put` returns a negative number the app fetches the server copy and merges field by field: stars take the larger; a best time takes the smaller and best kills the larger; coins and totals take the larger; owned items and medals take the union, settings take the phone's. Then it retries once.

## Running it locally
`npm run test:server` loads `server/local-stub.sql` (the two roles and `auth.uid()` that Supabase provides) and `server/schema.sql` into an in-process Postgres and runs five tests. Nothing needs installing and no account is needed.
