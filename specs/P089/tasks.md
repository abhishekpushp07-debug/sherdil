# P089 Server: a few events: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P089.01 [SOL] [T1] List the fifteen events
- [ ] P089.02 [SOL] [T1] Give every property a closed type
- [ ] P089.03 [SOL] [T1] Build only events that match
- [ ] P089.04 [SOL] [T1] Refuse any free text
- [ ] P089.05 [SOL] [T1] Switch off optional events under 18
- [ ] P089.06 [SOL] [T1] Treat unknown age as under 18
- [ ] P089.07 [SOL] [T1] Queue at most two hundred events
- [ ] P089.08 [SOL] [T1] Send a batch every sixty seconds
- [ ] P089.09 [SOL] [T1] Send early when a mission ends
- [ ] P089.10 [SOL] [T1] Add the batch insert call
- [ ] P089.11 [ASTRA] [T1] Keep a batch that failed
- [ ] P089.12 [SOL] [T1] Add one track function
- [ ] P089.13 [SOL] [T1] Run the event clock in the game
- [ ] P089.14 [SOL] [T1] Track first open, language and blood
- [ ] P089.15 [SOL] [T1] Track the end of the tutorial
- [ ] P089.16 [SOL] [T1] Build the mission end properties
- [ ] P089.17 [SOL] [T1] Track mission start and end
- [ ] P089.18 [SOL] [T1] Track the card picked
- [ ] P089.19 [SOL] [T1] Track revive offer and use
- [ ] P089.20 [SOL] [T1] Track an ad that was shown
- [ ] P089.21 [SOL] [T1] Track purchases and medals
- [ ] P089.22 [SOL] [T1] Track daily claim and Endless end
- [ ] P089.23 [SOL] [T1] Report crashes as fixed codes
- [ ] P089.24 [ASTRA] [T2] Write the owner's query sheet
- [ ] P089.25 [SOL] [T2] Phase gate: events without personal data

### P089.01  List the fifteen events   [SOL] [T1]
Goal:   One data file names exactly the fifteen events the game may send.
Read:   design/daily.json, server/schema.sql
Change: design/events.json, src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: the list has fifteen names" with fixed inputs and watch it fail. 2. Add first_open, tutorial_done, mission_start, mission_end, card_pick, revive_offer, revive_taken and ad_shown. 3. Add shop_buy, medal, daily_claim, endless_end, language, blood_switch and error. 4. Load the file in events.ts as a typed table. 5. Assert the count is fifteen and no name repeats.
Check:  npm run test:one -- "events: the list has fifteen names"
Expect: 1 pass, 0 fail
If stuck: Names longer than 40 characters are refused by the server.

### P089.02  Give every property a closed type   [SOL] [T1]
Goal:   Each event lists its properties as number, yes or no, or one of a fixed list holding every allowed id.
Read:   design/events.json, src/app/events.ts, src/core/types.ts
Change: design/events.json, test/app/events.test.ts
Do:     1. Write the test "events: every property has a closed type" and watch it fail. 2. Give mission_end won, stars, seconds, level and hurt; endless_end seconds and level; error a code: script, promise or save. 3. List every weapon, passive and saathi id, saathi_up and heal for card_pick, and every shop and medal id. 4. Assert no free text type, and compare the id lists with arsenal.ts, design/shop.json and design/medals.json.
Check:  npm run test:one -- "events: every property has a closed type"
Expect: 1 pass, 0 fail
If stuck: Hurt values are touch, bullet, sniper, shell and rock.

### P089.03  Build only events that match   [SOL] [T1]
Goal:   A builder returns an event only for a listed name with exactly the listed properties.
Read:   src/app/events.ts, design/events.json
Change: src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: unknown names and fields are refused" with fixed inputs and watch it fail. 2. Add makeEvent(name, props, now) returning the event or null. 3. Reject missing, extra and wrongly typed properties. 4. Reject numbers that are not finite.
Check:  npm run test:one -- "events: unknown names and fields are refused"
Expect: 1 pass, 0 fail
If stuck: NaN is a number to the type system and becomes null in JSON.

### P089.04  Refuse any free text   [SOL] [T1]
Goal:   A string that is not in the property's fixed list never enters an event.
Read:   src/app/events.ts, design/events.json
Change: src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: free text is refused" with fixed inputs and watch it fail. 2. Check every string against its allowed list. 3. Try a player name, a long sentence and a near miss of a valid id. 4. Allow error only a code from its list, never a message.
Check:  npm run test:one -- "events: free text is refused"
Expect: 1 pass, 0 fail
If stuck: Error messages can carry file paths or typed text, so send codes only.

### P089.05  Switch off optional events under 18   [SOL] [T1]
Goal:   Each event is marked essential or not, and a player less than 19 calendar years past birth sends only essential ones.
Read:   design/events.json, src/app/events.ts, docs/SAVE_FORMAT.md
Change: design/events.json, src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: under 18 sends only essential ones" and watch it fail. 2. Mark only error as essential in events.json. 3. Add allowed(name, birthYear, year), treating year minus birth year below 19 as under 18. 4. Test differences of 18 and 19.
Check:  npm run test:one -- "events: under 18 sends only essential ones"
Expect: 1 pass, 0 fail
If stuck: A birth year alone cannot prove the 18th birthday has passed, so a difference of 18 counts as young.

### P089.06  Treat unknown age as under 18   [SOL] [T1]
Goal:   Before a birth year is given, only essential events are accepted, using one shared adult rule in age.ts.
Read:   src/app/events.ts
Change: src/app/age.ts, src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: unknown age is treated as young" and watch it fail. 2. Create age.ts with isAdult(year, birthYear): false for null, true only when the difference is 19 or more. 3. Make allowed use isAdult for every event that is not essential. 4. Assert first_open is refused with no birth year and error is allowed.
Check:  npm run test:one -- "events: unknown age is treated as young"
Expect: 1 pass, 0 fail
If stuck: The privacy screen arrives in a later phase, so null is common until then.

### P089.07  Queue at most two hundred events   [SOL] [T1]
Goal:   The queue keeps the newest 200 events in memory and drops the oldest.
Read:   src/app/events.ts
Change: src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: queue holds at most 200" with fixed inputs and watch it fail. 2. Add addEvent(queue, event) returning a new queue. 3. Cut to the last 200 entries. 4. Assert the first event is gone after 201 adds. 5. Do not mutate the queue passed in.
Check:  npm run test:one -- "events: queue holds at most 200"
Expect: 1 pass, 0 fail
If stuck: Keep the newest ones; the latest mission tells more than the first.

### P089.08  Send a batch every sixty seconds   [SOL] [T1]
Goal:   A batch is due 60 seconds after the last send when the queue is not empty.
Read:   src/app/events.ts
Change: src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: a batch is due after 60 s" with fixed inputs and watch it fail. 2. Add isDue(state, now) with a 60000 window. 3. Return false for an empty queue. 4. Test 59 and 60 seconds with a passed-in clock.
Check:  npm run test:one -- "events: a batch is due after 60 s"
Expect: 1 pass, 0 fail
If stuck: Start the window at launch, not at zero, or the first tick sends one event.

### P089.09  Send early when a mission ends   [SOL] [T1]
Goal:   Adding mission_end or endless_end makes the queue due immediately.
Read:   src/app/events.ts
Change: src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: mission end sends at once" with fixed inputs and watch it fail. 2. Set a sendNow flag when either event is added. 3. Make isDue honour it and clear it after a send. 4. Assert a normal event does not set it. 5. Keep the queued events in their original order.
Check:  npm run test:one -- "events: mission end sends at once"
Expect: 1 pass, 0 fail
If stuck: Clear the flag even after a failed send, or it retries every tick.

### P089.10  Add the batch insert call   [SOL] [T1]
Goal:   The net interface has an insert call whose real adapter sends many events in one request and reports stored or offline.
Read:   src/platform/net.ts, src/platform/net-supabase.ts, server/schema.sql
Change: src/platform/net.ts, src/platform/net-supabase.ts, test/app/events.test.ts
Do:     1. Write the test "events: the insert adapter reports stored or offline" with a hand-made client. 2. Add insertEvents(playerId, batch) to net.ts; the fake answers offline. 3. In net-supabase.ts insert player_id, name, props and at in one request, without asking for rows back. 4. Assert one request for three events, and a returned error or a throw gives offline.
Check:  npm run test:one -- "events: the insert adapter reports stored or offline"
Expect: 1 pass, 0 fail
If stuck: Nobody may read events, so asking for rows back fails the whole insert.

### P089.11  Keep a batch that failed   [ASTRA] [T1]
Goal:   Sent events leave the queue and a failed send keeps them for the next window.
Read:   src/app/events.ts, src/platform/net.ts
Change: src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: a failed batch is kept" with fixed inputs and watch it fail. 2. Add flush(net, state, playerId, now). 3. Remove only the events that were sent, keeping ones added meanwhile. 4. Skip sending with no player id and allow one request at a time. 5. Wait a full window after a failure.
Check:  npm run test:one -- "events: a failed batch is kept"
Expect: 1 pass, 0 fail
If stuck: Emptying the whole queue after success loses events added during the request.

### P089.12  Add one track function   [SOL] [T1]
Goal:   One call records an event under the schema, age and cap rules, and one clock call flushes when due or hidden.
Read:   src/app/events.ts
Change: src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: track respects the age rule" for an adult, a child and a bad property. 2. Add track(state, save, name, props, now), returning the state unchanged when makeEvent or allowed refuses. 3. Add onClock(net, state, playerId, now, hidden) that calls flush when isDue or hidden. 4. In the same test assert onClock sends when due, sends when hidden, and otherwise does not.
Check:  npm run test:one -- "events: track respects the age rule"
Expect: 1 pass, 0 fail
If stuck: Check age at track time, so refused events never sit in memory.

### P089.13  Run the event clock in the game   [SOL] [T1]
Goal:   With a server client, events go through the real adapter, and main.ts runs the event clock without delaying frames.
Read:   src/app/events.ts, src/web/main.ts, src/platform/index.ts
Change: src/platform/index.ts, src/web/main.ts, test/app/events.test.ts
Do:     1. Write the test "events: the platform sends through the client" using netFor with a hand-made client. 2. Use the real insertEvents in netFor when the client exists. 3. In main.ts hold one event state and call onClock once a second and on page hidden, without awaiting. 4. In the test also assert main.ts text calls onClock.
Check:  npm run test:one -- "events: the platform sends through the client"
Expect: 1 pass, 0 fail
If stuck: Do not call the clock inside the 30 ticks a second rules loop.

### P089.14  Track first open, language and blood   [SOL] [T1]
Goal:   A pure function picks first_open once and the language and blood events from a save change, and main.ts tracks them.
Read:   src/app/events.ts, src/web/main.ts, docs/SAVE_FORMAT.md
Change: src/app/events.ts, src/web/main.ts, test/app/events.test.ts
Do:     1. Write the test "events: setting changes give their events" and watch it fail. 2. Add settingEvents(before, after) giving language 0 to 2 and blood_switch on or off only when changed. 3. In main.ts track first_open when seen lacks it, adding it to seen only when accepted. 4. In main.ts pass each settingEvents result to track.
Check:  npm run test:one -- "events: setting changes give their events"
Expect: 1 pass, 0 fail
If stuck: first_open before the age is known is refused, so do not mark it seen then.

### P089.15  Track the end of the tutorial   [SOL] [T1]
Goal:   A pure function answers true only on the save change that finishes the tutorial, and main.ts then tracks tutorial_done.
Read:   src/app/events.ts, src/app/tutorial.ts, src/web/main.ts
Change: src/app/events.ts, src/web/main.ts, test/app/events.test.ts
Do:     1. Write the test "events: tutorial done fires once" and watch it fail. 2. Add tutorialJustDone(beforeSeen, afterSeen, promptIds): true only when the last missing prompt id appears. 3. Take the prompt ids from tutorial.ts and leave that file unchanged. 4. In main.ts track tutorial_done when it returns true.
Check:  npm run test:one -- "events: tutorial done fires once"
Expect: 1 pass, 0 fail
If stuck: Testing only that it is finished would send it at every launch.

### P089.16  Build the mission end properties   [SOL] [T1]
Goal:   A pure function gives won, stars, seconds, level and the thing that hurt the player most.
Read:   src/app/events.ts, src/core/types.ts
Change: src/app/events.ts, test/app/events.test.ts
Do:     1. Write the test "events: mission end names the worst hurt" with fixed inputs and watch it fail. 2. Add missionEndProps(result, hurtBy). 3. Pick the HurtBy key with the largest damage. 4. Break ties in the listed order and give touch when all are zero.
Check:  npm run test:one -- "events: mission end names the worst hurt"
Expect: 1 pass, 0 fail
If stuck: hurtBy lives in the world stats, not in the run result.

### P089.17  Track mission start and end   [SOL] [T1]
Goal:   A pure function gives mission_end once per finished mission, or endless_end for mission 21, and main.ts tracks start and end.
Read:   src/app/events.ts, src/web/main.ts
Change: src/app/events.ts, src/web/main.ts, test/app/events.test.ts
Do:     1. Write the test "events: one end event per run" and watch it fail. 2. Add endEvent(missionId, before, after, props) returning an event only when status leaves playing or choosing. 3. Give endless_end seconds and level for mission 21, else mission_end from missionEndProps. 4. In main.ts track mission_start on world creation and pass each status change to endEvent.
Check:  npm run test:one -- "events: one end event per run"
Expect: 1 pass, 0 fail
If stuck: The end screen redraws each frame, so compare the status before and after.

### P089.18  Track the card picked   [SOL] [T1]
Goal:   A pure function turns a chosen card into its listed id, and main.ts tracks card_pick on each pick.
Read:   src/app/events.ts, src/web/main.ts, src/core/types.ts
Change: src/app/events.ts, src/web/main.ts, test/app/events.test.ts
Do:     1. Write the test "events: every card has a listed id" and watch it fail. 2. Add cardId(choice) with an exhaustive switch over the Choice union, giving saathi_up and heal their own ids. 3. Assert every choice kind gives an id that makeEvent accepts. 4. In main.ts track card_pick where the chosen index is put into the input.
Check:  npm run test:one -- "events: every card has a listed id"
Expect: 1 pass, 0 fail
If stuck: A saathi card can have no new kind, so give the upgrade its own id.

### P089.19  Track revive offer and use   [SOL] [T1]
Goal:   A pure function gives revive_offer when the offer starts and revive_taken when it is accepted, and main.ts tracks them.
Read:   src/app/events.ts, src/web/main.ts, src/app/revive.ts
Change: src/app/events.ts, src/web/main.ts, test/app/events.test.ts
Do:     1. Write the test "events: revive offer and take once each" and watch it fail. 2. Add reviveEvent(before, after) over the Offer union from revive.ts, returning a name or null. 3. Assert refused and timed out offers give no revive_taken, and unchanged offers give nothing. 4. In main.ts track the result with the mission number.
Check:  npm run test:one -- "events: revive offer and take once each"
Expect: 1 pass, 0 fail
If stuck: A failed or closed reward ad must not count as taken.

### P089.20  Track an ad that was shown   [SOL] [T1]
Goal:   A wrapper around the ads object reports each revive or double-coins ad that was shown, and never an unavailable one.
Read:   src/app/events.ts, src/platform/ads.ts, src/web/main.ts
Change: src/app/events.ts, src/web/main.ts, test/app/events.test.ts
Do:     1. Write the test "events: a shown ad is reported" with fakeAds answering earned, closed and unavailable. 2. Add withAdEvents(ads, kind, onShown): a copy of ads that calls onShown unless the answer is unavailable. 3. In main.ts wrap the ads object for runRevive with kind revive and for double coins with kind double. 4. Leave interstitial for phase 92, which adds its first caller.
Check:  npm run test:one -- "events: a shown ad is reported"
Expect: 1 pass, 0 fail
If stuck: The ads calls take the screen id since phase 18, so pass it through unchanged.

### P089.21  Track purchases and medals   [SOL] [T1]
Goal:   A pure function turns a save change into shop_buy and medal events, and main.ts tracks them.
Read:   src/app/events.ts, src/app/medals.ts, src/web/main.ts
Change: src/app/events.ts, src/web/main.ts, test/app/events.test.ts
Do:     1. Write the test "events: buys and medals come from the save" and watch it fail. 2. Add shopAndMedalEvents(before, after) from new ids in owned and medals. 3. Assert a refused buy and an unchanged save give nothing, and two new medals give two events. 4. In main.ts call it wherever a new save is written.
Check:  npm run test:one -- "events: buys and medals come from the save"
Expect: 1 pass, 0 fail
If stuck: Send ids, never display names, and never twice after a screen redraw.

### P089.22  Track daily claim and Endless end   [SOL] [T1]
Goal:   A pure function gives daily_claim only when a claim paid coins, and main.ts tracks it.
Read:   src/app/events.ts, src/app/daily.ts, src/web/main.ts
Change: src/app/events.ts, src/web/main.ts, test/app/events.test.ts
Do:     1. Write the test "events: only a paid claim is reported" and watch it fail. 2. Add dailyEvent(before, after) giving the new streakDay when lastDay changed and coins rose. 3. Assert an already answer and a sync that pays nothing give null. 4. In main.ts call it after the claim button only, not after a sync.
Check:  npm run test:one -- "events: only a paid claim is reported"
Expect: 1 pass, 0 fail
If stuck: Reconciling a claim is not a new claim; if the button handler is not in main.ts, stop.

### P089.23  Report crashes as fixed codes   [SOL] [T1]
Goal:   An uncaught error sends at most one error event per code per session, without its message.
Read:   src/app/events.ts, src/web/main.ts, design/events.json
Change: src/app/events.ts, test/app/events.test.ts, src/web/main.ts
Do:     1. Write the test "events: an error becomes a code" and assert no error text is inside the event. 2. Add errorCode(kind) for the codes script, promise and save. 3. Keep a set of codes already sent this session. 4. Listen for error and unhandledrejection in main.ts.
Check:  npm run test:one -- "events: an error becomes a code"
Expect: 1 pass, 0 fail
If stuck: A crash inside the frame loop repeats 60 times a second without the once-per-session rule.

### P089.24  Write the owner's query sheet   [ASTRA] [T2]
Goal:   docs/QUERIES.md holds ready questions about where players stop, each proven to run on the real schema.
Read:   server/schema.sql, server/local-stub.sql, design/events.json
Change: docs/QUERIES.md, tools/queries-check.ts
Do:     1. Write SQL for players per step, mission win rate, worst hurt, revive use and error counts. 2. Put one plain Hinglish line above each query saying what it answers. 3. Write tools/queries-check.ts running every sql block in PGlite after stub and schema. 4. Make it exit 1 on a failing query or fewer than five blocks.
Check:  node tools/queries-check.ts
Expect: five or more queries run, exit code 0
If stuck: Property values are text when read from jsonb, so cast numbers before averaging.

### P089.25  Phase gate: events without personal data   [SOL] [T2]
Goal:   Every success line of phase 89 points at code or a test, and the phase is marked Converged.
Read:   specs/P089/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P089/tasks.md
Do:     1. Walk each success line in specs/P089/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
