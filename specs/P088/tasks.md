# P088 Server: daily reward and remote settings: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P088.01 [ASTRA] [T1] Make the claim_daily call real
- [ ] P088.02 [SOL] [T1] Choose the real claim in the platform
- [ ] P088.03 [SOL] [T1] Pay nothing when the server says already
- [ ] P088.04 [SOL] [T1] Survive an unknown server amount
- [ ] P088.05 [SOL] [T1] Claim offline until signed in
- [ ] P088.06 [ASTRA] [T1] Let the server overrule a moved clock
- [ ] P088.07 [ASTRA] [T1] Settle a claim the server answered late
- [ ] P088.08 [SOL] [T1] Adopt the server streak day
- [ ] P088.09 [SOL] [T1] Never take coins back on sync
- [ ] P088.10 [SOL] [T1] Keep the mark when sync fails
- [ ] P088.11 [SOL] [T1] Wait for identity before syncing
- [ ] P088.12 [SOL] [T1] Keep the daily mark through merges
- [ ] P088.13 [SOL] [T1] Sync after sign-in and cloud pull
- [ ] P088.14 [SOL] [T1] Write only when the sync changed something
- [ ] P088.15 [SOL] [T1] Define remote settings with safe defaults
- [ ] P088.16 [SOL] [T1] Add the config read call
- [ ] P088.17 [SOL] [T1] Keep the config for a day
- [ ] P088.18 [SOL] [T1] Store the config on the phone
- [ ] P088.19 [SOL] [T1] Load config from cache or server
- [ ] P088.20 [SOL] [T1] Read the config at launch
- [ ] P088.21 [SOL] [T1] Validate the ad frequency
- [ ] P088.22 [SOL] [T1] Validate the minimum ad mission
- [ ] P088.23 [SOL] [T1] Validate event dates
- [ ] P088.24 [SOL] [T1] Prove bad server values do no harm
- [ ] P088.25 [SOL] [T2] Phase gate: daily reward and remote settings

### P088.01  Make the claim_daily call real   [ASTRA] [T1]
Goal:   The real claimDaily answers paid with coins for a positive reply, already for zero, and offline for any error.
Read:   src/platform/net.ts, src/platform/net-supabase.ts, server/schema.sql
Change: src/platform/net-supabase.ts, test/app/daily.test.ts
Do:     1. Write the test "daily adapter: zero means already claimed" with a hand-made client and watch it fail. 2. Implement claimDaily in net-supabase.ts by calling claim_daily with no arguments. 3. Return the three-member union that net.ts declares. 4. In the test assert 100, 0, a returned error and a thrown error give paid, already, offline, offline.
Check:  npm run test:one -- "daily adapter: zero means already claimed"
Expect: 1 pass, 0 fail
If stuck: Zero means already claimed today, not a failed call.

### P088.02  Choose the real claim in the platform   [SOL] [T1]
Goal:   With a server client the platform claims through the server, and with no client it answers offline.
Read:   src/platform/index.ts, src/platform/net-supabase.ts, src/platform/net.ts
Change: src/platform/index.ts, test/app/daily.test.ts
Do:     1. Write the test "daily platform: the real claim needs a client" using a null client and a hand-made client. 2. Export netFor(client) from index.ts, taking claimDaily from net-supabase.ts only when the client exists. 3. Use netFor for the platform net, keeping every other call as it is today. 4. Create no client at import time and no second client.
Check:  npm run test:one -- "daily platform: the real claim needs a client"
Expect: 1 pass, 0 fail
If stuck: Creating a second Supabase client would lose the signed-in session.

### P088.03  Pay nothing when the server says already   [SOL] [T1]
Goal:   An already answer marks today claimed and leaves coins, streak day and claim count unchanged, so the daily screen shows the claimed state at once.
Read:   src/app/daily.ts, test/app/daily.test.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily server: already pays nothing" with fixed inputs and watch it fail. 2. Call claimToday with a fake net answering already. 3. Set only lastDay in that branch of claimToday. 4. Assert coins, streakDay and claims are unchanged.
Check:  npm run test:one -- "daily server: already pays nothing"
Expect: 1 pass, 0 fail
If stuck: Leaving lastDay old shows the claim button again for ever.

### P088.04  Survive an unknown server amount   [SOL] [T1]
Goal:   A paid amount missing from the reward table is still paid and the streak moves one day on.
Read:   src/app/daily.ts, design/daily.json, test/app/daily.test.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily server: an unknown amount keeps the row" with fixed inputs and watch it fail. 2. Answer paid with 123 coins from the fake net. 3. Add exactly those coins in claimToday. 4. Set streakDay with nextDay when no table row matches. 5. Mark lastDay as today.
Check:  npm run test:one -- "daily server: an unknown amount keeps the row"
Expect: 1 pass, 0 fail
If stuck: Looking up a missing amount must not set streakDay to zero.

### P088.05  Claim offline until signed in   [SOL] [T1]
Goal:   A player without a player id, or with server use switched off, claims by the phone rule only.
Read:   src/app/daily.ts, test/app/daily.test.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily server: no identity claims offline" with fixed inputs and watch it fail. 2. Make claimToday skip the server when playerId is null or serverOff is true. 3. Assert the fake net received no call. 4. Check the offline claim still records unsentDay.
Check:  npm run test:one -- "daily server: no identity claims offline"
Expect: 1 pass, 0 fail
If stuck: Calling the server signed out looks like offline only after the three second wait.

### P088.06  Let the server overrule a moved clock   [ASTRA] [T1]
Goal:   A phone set one day ahead gets no coins when the server says today is claimed.
Read:   src/app/daily.ts, test/app/daily.test.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily server: a moved clock earns nothing online" with fixed inputs and watch it fail. 2. Claim once, then claim with tomorrow's date and a net answering already. 3. Assert no coins were added the second time. 4. Fix claimToday if it pays from the phone rule before the server answers.
Check:  npm run test:one -- "daily server: a moved clock earns nothing online"
Expect: 1 pass, 0 fail
If stuck: The phone check may refuse a claim, but online it must never pay one by itself.

### P088.07  Settle a claim the server answered late   [ASTRA] [T1]
Goal:   After a timeout paid offline, the next sync hears already and coins stay unchanged.
Read:   src/app/daily.ts, test/app/daily.test.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily server: a late claim is settled without coins" with fixed inputs and watch it fail. 2. Time out the first claim, then run syncDaily with a net answering already. 3. Assert one payment in total and unsentDay cleared. 4. Ignore the late first answer completely.
Check:  npm run test:one -- "daily server: a late claim is settled without coins"
Expect: 1 pass, 0 fail
If stuck: Adding the late answer on top pays the same day twice.

### P088.08  Adopt the server streak day   [SOL] [T1]
Goal:   Reconciling a claim for today takes the server's streak day and leaves coins as they are.
Read:   src/app/daily.ts, design/daily.json, test/app/daily.test.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily sync: the server streak day wins" with fixed inputs and watch it fail. 2. Give an offline day 3 and a server paid amount for day 1. 3. Set streakDay in syncDaily from the server amount. 4. Assert coins are unchanged and unsentDay is null.
Check:  npm run test:one -- "daily sync: the server streak day wins"
Expect: 1 pass, 0 fail
If stuck: The server cannot pay past days, so its row may be behind the phone.

### P088.09  Never take coins back on sync   [SOL] [T1]
Goal:   Whatever the server answers on sync, the coin total never goes down.
Read:   src/app/daily.ts, test/app/daily.test.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily sync: coins are never taken back" with fixed inputs and watch it fail. 2. Try paid lower, paid higher and already in one test. 3. Assert coins equal the value before syncDaily each time. 4. Remove any subtraction or second payment from syncDaily.
Check:  npm run test:one -- "daily sync: coins are never taken back"
Expect: 1 pass, 0 fail
If stuck: Coins may already be spent, so subtracting could go below zero.

### P088.10  Keep the mark when sync fails   [SOL] [T1]
Goal:   An offline or thrown answer leaves unsentDay in place for the next try.
Read:   src/app/daily.ts, test/app/daily.test.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily sync: a failure keeps the mark" with fixed inputs and watch it fail. 2. Answer offline once and reject the promise once. 3. Return the save unchanged in both cases. 4. Keep unsentDay dated today so a later sync can send it.
Check:  npm run test:one -- "daily sync: a failure keeps the mark"
Expect: 1 pass, 0 fail
If stuck: A thrown error that escapes syncDaily would stop the start-up code.

### P088.11  Wait for identity before syncing   [SOL] [T1]
Goal:   Without a player id the mark stays and no server call is made, ready to be sent after a later successful sign-in.
Read:   src/app/daily.ts, test/app/daily.test.ts
Change: src/app/daily.ts, test/app/daily.test.ts
Do:     1. Write the test "daily sync: no identity waits" with fixed inputs and watch it fail. 2. Run syncDaily with playerId null and with serverOff true. 3. Assert the fake net received no call. 4. Keep unsentDay, except an older day which is still dropped.
Check:  npm run test:one -- "daily sync: no identity waits"
Expect: 1 pass, 0 fail
If stuck: Clearing the mark before sign-in loses the claim from the server's record.

### P088.12  Keep the daily mark through merges   [SOL] [T1]
Goal:   A cloud merge keeps the phone's unsentDay and clears it when the merged claim day is later.
Read:   src/app/merge.ts, src/app/daily.ts
Change: src/app/merge.ts, test/app/merge.test.ts
Do:     1. Write the test "merge: the daily mark stays with the phone" with fixed inputs and watch it fail. 2. Take daily.unsentDay from the phone save. 3. Set it to null when the merged lastDay is later than it. 4. Assert the server mark is never copied.
Check:  npm run test:one -- "merge: the daily mark stays with the phone"
Expect: 1 pass, 0 fail
If stuck: Copying another phone's mark would send its claim again.

### P088.13  Sync after sign-in and cloud pull   [SOL] [T1]
Goal:   The start-up claim sync runs only after sign-in and cloud pull have finished, and the title screen never waits.
Read:   src/web/main.ts, src/app/daily.ts, src/app/daily-screen.ts
Change: src/app/daily.ts, src/web/main.ts, test/app/daily.test.ts
Do:     1. Write the test "daily start: sync runs after sign-in and pull" with fake steps that record their order. 2. Add afterSignIn(signIn, pull, sync) in daily.ts, running the three in that order. 3. Call it from main.ts without awaiting before the first frame, applying sync to the newest save. 4. Move any earlier start-up syncDaily call into it and keep the online-event call.
Check:  npm run test:one -- "daily start: sync runs after sign-in and pull"
Expect: 1 pass, 0 fail
If stuck: If the start-up syncDaily call lives in a file not listed here, stop and name it.

### P088.14  Write only when the sync changed something   [SOL] [T1]
Goal:   A sync with nothing to do returns the same object, so nothing is written or pushed.
Read:   src/app/daily.ts, test/app/daily.test.ts, src/web/main.ts
Change: src/app/daily.ts, test/app/daily.test.ts, src/web/main.ts
Do:     1. Write the test "daily sync: an unchanged save is returned as is" with fixed inputs and watch it fail. 2. Return the input object when there is no unsentDay. 3. In main.ts write the save only when the returned object differs. 4. Redraw the home badge after a write.
Check:  npm run test:one -- "daily sync: an unchanged save is returned as is"
Expect: 1 pass, 0 fail
If stuck: Writing every launch starts a cloud push that changes nothing.

### P088.15  Define remote settings with safe defaults   [SOL] [T1]
Goal:   A typed config exists with ad every 3, minimum mission 3 and no events.
Read:   src/app/config.ts, server/schema.sql
Change: src/app/config.ts, test/app/config.test.ts
Do:     1. Write the test "config: defaults apply when nothing is set" with fixed inputs and watch it fail. 2. Create the Config type with adEvery, adMinMission and events. 3. Export DEFAULT_CONFIG with 3, 3 and an empty list. 4. Add parseConfig(rows) returning the defaults for an empty list.
Check:  npm run test:one -- "config: defaults apply when nothing is set"
Expect: 1 pass, 0 fail
If stuck: These defaults must equal the ad rules in the design, not looser ones.

### P088.16  Add the config read call   [SOL] [T1]
Goal:   The net interface has a config read call whose real adapter returns rows, or offline on any error, without a player id.
Read:   src/platform/net.ts, src/platform/net-supabase.ts, server/schema.sql
Change: src/platform/net.ts, src/platform/net-supabase.ts, test/app/config.test.ts
Do:     1. Write the test "config: the adapter returns rows or offline" with a hand-made client. 2. Add configGet to net.ts returning rows or offline; the fake answers offline. 3. In net-supabase.ts select key and value from the config table, keeping values as unknown. 4. Assert rows come through, and a returned error and a throw both give offline.
Check:  npm run test:one -- "config: the adapter returns rows or offline"
Expect: 1 pass, 0 fail
If stuck: Visitors may read config, so this call must not require a player id.

### P088.17  Keep the config for a day   [SOL] [T1]
Goal:   A config read less than 24 hours ago is not fetched again.
Read:   src/app/config.ts
Change: src/app/config.ts, test/app/config.test.ts
Do:     1. Write the test "config: cache is fresh for 24 h" with fixed inputs and watch it fail. 2. Add isFresh(readAt, now) with a 24 hour window. 3. Treat a read time in the future as stale. 4. Test one minute either side of 24 hours.
Check:  npm run test:one -- "config: cache is fresh for 24 h"
Expect: 1 pass, 0 fail
If stuck: A phone clock set backwards must not freeze the cache for ever.

### P088.18  Store the config on the phone   [SOL] [T1]
Goal:   Raw rows and read time are stored under their own key and unreadable data is ignored.
Read:   src/app/config.ts, src/platform/storage.ts
Change: src/app/config.ts, test/app/config.test.ts
Do:     1. Write the test "config: broken cache falls back" with fixed inputs and watch it fail. 2. Store rows and readAt under sher-choti-config-v1 through the storage interface. 3. Re-parse stored rows with parseConfig on every load. 4. Return defaults for missing or broken text.
Check:  npm run test:one -- "config: broken cache falls back"
Expect: 1 pass, 0 fail
If stuck: Do not put config inside the save, or it would travel to the cloud.

### P088.19  Load config from cache or server   [SOL] [T1]
Goal:   loadConfig returns fresh cache, else server rows, else old cache, else defaults, and a holder gives defaults until it resolves.
Read:   src/app/config.ts, src/platform/net.ts, src/platform/storage.ts
Change: src/app/config.ts, test/app/config.test.ts
Do:     1. Write the test "config: offline uses the old cache" covering all four paths with fakes. 2. Add loadConfig(net, storage, now) in that order, writing the cache only after a successful fetch. 3. Add configHolder(load) whose current() is DEFAULT_CONFIG until the load promise resolves, then its value. 4. Test the holder before and after resolving in the same test. 5. Return the parsed Config, never the raw rows.
Check:  npm run test:one -- "config: offline uses the old cache"
Expect: 1 pass, 0 fail
If stuck: A failed fetch must not replace a good old cache with defaults.

### P088.20  Read the config at launch   [SOL] [T1]
Goal:   With a server client the platform reads real config rows, and main.ts loads them at launch without awaiting.
Read:   src/app/config.ts, src/web/main.ts, src/platform/index.ts
Change: src/platform/index.ts, src/web/main.ts, test/app/config.test.ts
Do:     1. Write the test "config: launch reads through the client without waiting" and watch it fail. 2. Use the real configGet in netFor when the client exists. 3. In main.ts create one configHolder(() => loadConfig(...)) at launch with the existing net and storage. 4. In the test call netFor with a fake client, and assert main.ts text has configHolder( and no "await loadConfig".
Check:  npm run test:one -- "config: launch reads through the client without waiting"
Expect: 1 pass, 0 fail
If stuck: Awaiting it would leave a blank screen on a slow network.

### P088.21  Validate the ad frequency   [SOL] [T1]
Goal:   The ad_every key is used only as a whole number from 3 to 10, and every other value leaves the built-in default of 3 in place.
Read:   src/app/config.ts
Change: src/app/config.ts, test/app/config.test.ts
Do:     1. Write the test "config: ad_every accepts only 3 to 10" with fixed inputs and watch it fail. 2. Parse the ad_every row into adEvery. 3. Ignore strings, fractions, 2, 0, 11 and null. 4. Assert 5 is accepted. 5. Assert the other fields keep their defaults.
Check:  npm run test:one -- "config: ad_every accepts only 3 to 10"
Expect: 1 pass, 0 fail
If stuck: Values under 3 would show more ads than the design allows.

### P088.22  Validate the minimum ad mission   [SOL] [T1]
Goal:   The ad_min_mission key is used only as a whole number from 3 to 20.
Read:   src/app/config.ts
Change: src/app/config.ts, test/app/config.test.ts
Do:     1. Write the test "config: ad_min_mission never goes below 3" with fixed inputs and watch it fail. 2. Parse the ad_min_mission row into adMinMission. 3. Ignore anything outside 3 to 20 or not a whole number. 4. Assert 6 is accepted and 1 is ignored. 5. Keep the range as two named constants beside the parser.
Check:  npm run test:one -- "config: ad_min_mission never goes below 3"
Expect: 1 pass, 0 fail
If stuck: No remote value may allow an ad before mission 3 is won.

### P088.23  Validate event dates   [SOL] [T1]
Goal:   The events key keeps only entries with a short id and two real dates in order.
Read:   src/app/config.ts
Change: src/app/config.ts, test/app/config.test.ts
Do:     1. Write the test "config: events need valid dates" with fixed inputs and watch it fail. 2. Parse events as a list of id, from and to. 3. Require YYYY-MM-DD dates that exist, with from not after to. 4. Keep at most 10 entries and ids of lowercase letters, digits and underscore.
Check:  npm run test:one -- "config: events need valid dates"
Expect: 1 pass, 0 fail
If stuck: A date like 30 February parses in some ways, so compare it back to the string.

### P088.24  Prove bad server values do no harm   [SOL] [T1]
Goal:   Through loadConfig, one bad key falls back alone while good keys still apply and unknown keys are ignored.
Read:   src/app/config.ts
Change: src/app/config.ts, test/app/config.test.ts
Do:     1. Write the test "config: a bad server value changes nothing" with fixed inputs and watch it fail. 2. Feed rows with one bad value, one good value and one unknown key. 3. Assert the bad key gives its default and the good key applies. 4. Feed a non-list reply and assert all defaults, without a throw.
Check:  npm run test:one -- "config: a bad server value changes nothing"
Expect: 1 pass, 0 fail
If stuck: Rejecting the whole config for one typo would hide every other setting.

### P088.25  Phase gate: daily reward and remote settings   [SOL] [T2]
Goal:   Every success line of phase 88 points at code or a test, and the phase is marked Converged.
Read:   specs/P088/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P088/tasks.md
Do:     1. Walk each success line in specs/P088/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
