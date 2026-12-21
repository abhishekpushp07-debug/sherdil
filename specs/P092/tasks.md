# P092 Ads: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P092.01 [YOU] [T5] Owner creates the ads account and two units
- [ ] P092.02 [ASTRA] [T5] Choose the ads plugin and record why
- [ ] P092.03 [ASTRA] [T1] Install the ads plugin and app id
- [ ] P092.04 [ASTRA] [T5] Confirm the ads build still passes 16 kB
- [ ] P092.05 [SOL] [T1] Add consent to the ads interface
- [ ] P092.06 [ASTRA] [T1] Show the consent form on Android
- [ ] P092.07 [SOL] [T1] Ask consent after tribute and before ads start
- [ ] P092.08 [SOL] [T1] Start the ads plugin and load ads
- [ ] P092.09 [SOL] [T1] Show a full-screen ad and return
- [ ] P092.10 [SOL] [T1] Show a rewarded ad and report the reward
- [ ] P092.11 [SOL] [T1] Pick Android ads and silence the game
- [ ] P092.12 [SOL] [T1] Start the rules engine with mission three
- [ ] P092.13 [SOL] [T1] Allow ads only after again or next
- [ ] P092.14 [SOL] [T1] Show only one press in three
- [ ] P092.15 [SOL] [T1] Keep 90 seconds between ads
- [ ] P092.16 [SOL] [T1] Refuse ads on tribute, story and flag
- [ ] P092.17 [SOL] [T1] Run the rules from Ek Baar Aur and next
- [ ] P092.18 [SOL] [T1] Give one revive for a watched ad
- [ ] P092.19 [SOL] [T1] Double the coins for a watched ad
- [ ] P092.20 [SOL] [T1] Hide reward buttons when no ad is ready
- [ ] P092.21 [SOL] [T1] Use test ad ids in debug builds
- [ ] P092.22 [ASTRA] [T1] Guard the release build against wrong ids
- [ ] P092.23 [SOL] [T1] Test every ad rule together
- [ ] P092.24 [ASTRA] [T1] Send non-personalised requests under 18
- [ ] P092.25 [SOL] [T2] Phase gate: converge and tick the success list

### P092.01  Owner creates the ads account and two units   [YOU] [T5]
Goal:   The owner has an ads account, an app entry, one rewarded unit and one full-screen unit, and has sent the three ids.
Read:   -
Change: docs/ADS.md
Do:     1. Tell him: "AdMob par account banaiye, apne Google account se. Payment details sirf aap khud bharenge, chat mein mat bhejiye." 2. Tell him: "Apps mein \"Add app\" dabaiye, Android chuniye, phir \"Add ad unit\" mein \"Rewarded\" banaiye." 3. Tell him: "Dobara \"Add ad unit\" dabaiye aur \"Interstitial\" banaiye. App ID aur dono Ad unit ID copy karke bhejiye." 4. Write the three ids he sends in docs/ADS.md, and nothing else from his account.
Check:  YOU: he pastes the App ID and both Ad unit IDs, and writes that the app shows "Rewarded" and "Interstitial".
Expect: his three pasted ids are written in docs/ADS.md, and nothing else from his account
If stuck: An app id contains a tilde and a unit id contains a slash, so do not swap them.

### P092.02  Choose the ads plugin and record why   [ASTRA] [T5]
Goal:   docs/ADS.md names one plugin and version that supports the installed Capacitor major, 16 kB pages and a consent form.
Read:   package.json, docs/RELEASE.md, docs/ADS.md
Change: docs/ADS.md
Do:     1. Check the current Capacitor major in package.json, then read the plugin's own release notes on the web. 2. Confirm it offers rewarded, full-screen and the consent form on that major. 3. Record the 16 kB page evidence, the version, the source links and the date. 4. If none qualifies, stop and report; do not downgrade Capacitor.
Check:  LOOK: open docs/ADS.md and read the plugin section.
Expect: It names one plugin, its version, two source links and the date checked.
If stuck: An old plugin may install cleanly and still ship a library with 4 kB alignment.

### P092.03  Install the ads plugin and app id   [ASTRA] [T1]
Goal:   The chosen plugin is installed and the Android manifest carries the app id.
Read:   docs/ADS.md, package.json, android/app/src/main/AndroidManifest.xml
Change: package.json, android/app/src/main/AndroidManifest.xml, tools/android-check.ts
Do:     1. Install exactly the plugin and version recorded in docs/ADS.md, then run "npx cap sync android". 2. Add the ads app id meta-data in the manifest, using Google's sample app id for now. 3. Make tools/android-check.ts fail when the meta-data line or the plugin in package.json is missing. 4. Run node tools/android-check.ts.
Check:  node tools/android-check.ts
Expect: It prints "ads app id ok" among the other lines and exits with code 0.
If stuck: A missing app id crashes the app at launch; sync also rewrites generated gradle files, which is expected.

### P092.04  Confirm the ads build still passes 16 kB   [ASTRA] [T5]
Goal:   The debug build with the plugin passes the same 16 kB page check as phase 90.
Read:   docs/ADS.md, docs/ANDROID_CHECKS.md
Change: docs/ADS.md
Do:     1. Build the debug APK with the plugin installed, using node tools/apk.ts. 2. Run node tools/pagesize.ts on that new APK. 3. Write the result and the APK size before and after in docs/ADS.md. 4. If any library fails, stop and write it down as blocked.
Check:  LOOK: open docs/ADS.md and find the 16 kB result line.
Expect: The line says pass and shows both APK sizes.
If stuck: Checking the old APK proves nothing, so rebuild first.

### P092.05  Add consent to the ads interface   [SOL] [T1]
Goal:   The ads interface can ask consent, load with a personalised flag and say readiness per ad kind.
Read:   src/platform/ads.ts, src/platform/index.ts
Change: src/platform/ads.ts, src/platform/index.ts, test/app/ads.test.ts
Do:     1. Write the test "ads consent fake: the default answer allows non-personalised requests". 2. Add gatherConsent (granted, limited, unavailable) and load(personal) to Ads; the fake answers limited. 3. Give isReady an optional kind, rewarded by default, so existing callers still compile. 4. Pass the new calls through the phase 18 screen wrapper in index.ts.
Check:  npm run test:one -- "ads consent fake"
Expect: 1 pass, 0 fail
If stuck: Unavailable means no ads this launch, and an offline first launch must not block the game.

### P092.06  Show the consent form on Android   [ASTRA] [T1]
Goal:   The Android ads object shows the consent form when the law requires it and reports the answer.
Read:   src/platform/ads.ts, docs/ADS.md
Change: src/platform/ads-android.ts, test/app/ads.test.ts
Do:     1. Write the test "ads form: a required form is shown once through the fake plugin". 2. Create androidAds(plugin) with gatherConsent: request information, then show the form only if required. 3. Return unavailable when either call fails, and let the other calls answer unavailable for now. 4. Keep the plugin passed in, so tests use a fake.
Check:  npm run test:one -- "ads form"
Expect: 1 pass, 0 fail
If stuck: Read the plugin's real method names from its type file and do not guess them.

### P092.07  Ask consent after tribute and before ads start   [SOL] [T1]
Goal:   startAds loads nothing until consent answers, and main.ts calls it when the tribute is left.
Read:   src/web/main.ts, src/platform/ads.ts
Change: src/app/adstart.ts, src/web/main.ts, test/app/ads.test.ts
Do:     1. Write the test "ads start: nothing loads before the tribute is left and consent answers". 2. Add startAds(ads, personal) that awaits gatherConsent, then calls load(personal) unless unavailable. 3. In main.ts call it once when the player leaves the tribute, with personal false for now. 4. In the same test assert main.ts text calls startAds.
Check:  npm run test:one -- "ads start"
Expect: 1 pass, 0 fail
If stuck: A consent form that opens over the tribute breaks the respect rule.

### P092.08  Start the ads plugin and load ads   [SOL] [T1]
Goal:   The Android ads object starts the plugin once, and load keeps one full-screen ad ready using Google's sample unit id.
Read:   src/platform/ads-android.ts, src/platform/ads.ts, docs/ADS.md
Change: src/platform/ads-android.ts, test/app/ads.test.ts
Do:     1. Write the test "ads load: a loaded interstitial makes isReady true". 2. Start the plugin once, then load the full-screen sample unit inside load(personal). 3. Set ready to false while loading and after a failed load. 4. Retry a failed load only at the next natural call.
Check:  npm run test:one -- "ads load"
Expect: 1 pass, 0 fail
If stuck: Never load the owner's real ids from docs/ADS.md while testing.

### P092.09  Show a full-screen ad and return   [SOL] [T1]
Goal:   Showing a full-screen ad finishes when it closes or fails, and then loads the next one.
Read:   src/platform/ads-android.ts
Change: src/platform/ads-android.ts, test/app/ads.test.ts
Do:     1. Write the test "ads show: a failed interstitial still resolves and reloads". 2. Resolve showInterstitial on the dismissed event or the failed-to-show event. 3. Remove the listeners after each show and load the next ad. 4. Resolve at once when nothing is ready.
Check:  npm run test:one -- "ads show"
Expect: 1 pass, 0 fail
If stuck: An unresolved promise leaves the player stuck on the result screen for ever.

### P092.10  Show a rewarded ad and report the reward   [SOL] [T1]
Goal:   A rewarded ad answers earned only when the plugin says the reward was given, else closed or unavailable.
Read:   src/platform/ads-android.ts, src/platform/ads.ts
Change: src/platform/ads-android.ts, test/app/ads.test.ts
Do:     1. Write the test "ads reward: closing early gives closed, not earned". 2. Keep the existing union: earned, closed or unavailable. 3. Set earned only on the reward event, resolve on close, and unavailable on a failed show. 4. Load the rewarded sample unit in load and reload it after each show.
Check:  npm run test:one -- "ads reward"
Expect: 1 pass, 0 fail
If stuck: The reward event and the close event arrive as two separate calls.

### P092.11  Pick Android ads and silence the game   [SOL] [T1]
Goal:   On a phone the Android ads object is picked behind the screen refusal, and showQuiet mutes around a show.
Read:   src/platform/index.ts, src/app/lifecycle.ts
Change: src/platform/index.ts, src/app/adstart.ts, test/app/ads.test.ts
Do:     1. Write the test "ads quiet: sound is muted during a show and restored after". 2. Add showQuiet(show, setAudible) that mutes, awaits, then restores even after a failure. 3. Pick androidAds in index.ts on a native platform, keeping the phase 18 wrapper around it. 4. Keep the fake in the browser.
Check:  npm run test:one -- "ads quiet"
Expect: 1 pass, 0 fail
If stuck: Restoring sound must respect the saved sound and music switches.

### P092.12  Start the rules engine with mission three   [SOL] [T1]
Goal:   One pure function refuses every full-screen ad until the configured minimum mission, 3 by default, is won.
Read:   docs/SAVE_FORMAT.md, src/app/config.ts
Change: src/app/adrules.ts, test/app/ads.test.ts
Do:     1. Write the test "ad rules mission: no interstitial before mission 3 is won". 2. Define AdState with minWon, adEvery, trigger, pressCount, nowMs, lastShownMs and screenId. 3. Add mayShowInterstitial(state) returning false while minWon is false. 4. Add gateWon(stars, minMission), true when that mission has stars above zero, and test it.
Check:  npm run test:one -- "ad rules mission"
Expect: 1 pass, 0 fail
If stuck: The caller passes adMinMission from the phase 88 config, so no 3 is hard coded here.

### P092.13  Allow ads only after again or next   [SOL] [T1]
Goal:   Only the Ek Baar Aur and next buttons can lead to a full-screen ad.
Read:   src/app/adrules.ts
Change: src/app/adrules.ts, test/app/ads.test.ts
Do:     1. Write the test "ad rules trigger: home and back never show an ad". 2. Make trigger a union of again, next, home, back and other. 3. Return false for every kind except again and next. 4. Keep the mission 3 rule unchanged.
Check:  npm run test:one -- "ad rules trigger"
Expect: 1 pass, 0 fail
If stuck: A plain string lets a typo pass, so use the union type.

### P092.14  Show only one press in three   [SOL] [T1]
Goal:   With the default config, only the third, sixth and ninth eligible presses may show an ad.
Read:   src/app/adrules.ts
Change: src/app/adrules.ts, test/app/ads.test.ts
Do:     1. Write the test "ad rules third: only every third eligible press passes". 2. Require pressCount to be a positive multiple of state.adEvery. 3. Add countPress(count, trigger) that counts only again and next. 4. Keep the count in memory, starting at zero each launch.
Check:  npm run test:one -- "ad rules third"
Expect: 1 pass, 0 fail
If stuck: Counting before mission 3 is won would let an ad appear on the very first press after it.

### P092.15  Keep 90 seconds between ads   [SOL] [T1]
Goal:   mayShowInterstitial refuses until 90 seconds have passed since the given last ad time.
Read:   src/app/adrules.ts
Change: src/app/adrules.ts, test/app/ads.test.ts
Do:     1. Write the test "ad rules gap: 89999 ms refuses and 90000 ms allows". 2. Return false while nowMs minus lastShownMs is under 90000. 3. Treat a null lastShownMs as long ago. 4. Take both times from the caller, never from a clock inside the rule.
Check:  npm run test:one -- "ad rules gap"
Expect: 1 pass, 0 fail
If stuck: Use the monotonic clock from the platform, because a player can change the phone time.

### P092.16  Refuse ads on tribute, story and flag   [SOL] [T1]
Goal:   Both ad kinds are refused on the tribute, story, flag and credits screens.
Read:   src/app/adrules.ts, src/platform/ads.ts
Change: src/app/adrules.ts, src/platform/ads.ts, test/app/ads.test.ts
Do:     1. Write the test "ad rules sacred: tribute, story and flag refuse both ad kinds". 2. Make mayShowInterstitial return false when canShowAd(screenId) is false. 3. Add tribute, story, flag and credits to the existing refusal list if any is missing. 4. Test the rewarded call through the screen wrapper too.
Check:  npm run test:one -- "ad rules sacred"
Expect: 1 pass, 0 fail
If stuck: Use the phase 18 and 73 refusal list; a second list will drift.

### P092.17  Run the rules from Ek Baar Aur and next   [SOL] [T1]
Goal:   onAdvance starts the mission after any ad answer, and main.ts uses it for Ek Baar Aur and next.
Read:   src/app/adrules.ts, src/app/screens.ts, src/web/main.ts
Change: src/app/adstart.ts, src/web/main.ts, test/app/ads.test.ts
Do:     1. Write the test "ad press: the mission starts after the ad closes or fails". 2. Add onAdvance: count the press, ask mayShowInterstitial with config values, show through showQuiet, then start. 3. Ignore further presses while one is running, and return the close time as lastShownMs. 4. In main.ts call it from both buttons and track ad_shown interstitial when the answer is shown. 5. In the same test assert main.ts text calls onAdvance.
Check:  npm run test:one -- "ad press"
Expect: 1 pass, 0 fail
If stuck: A double tap can start two missions unless the second press is ignored.

### P092.18  Give one revive for a watched ad   [SOL] [T1]
Goal:   Only an earned rewarded ad revives the soldier, and main.ts runs it muted.
Read:   src/app/revive.ts, src/web/main.ts, src/platform/ads.ts
Change: src/app/revive.ts, src/web/main.ts, test/app/ads.test.ts
Do:     1. Write the test "ad revive: dismissed or failed leads to the lose screen". 2. Make runRevive accept only kind earned; closed and unavailable give refused. 3. In main.ts run it through showQuiet and record lastShownMs when it returns. 4. Assert earned revives, both others do not, and main.ts text calls showQuiet.
Check:  npm run test:one -- "ad revive"
Expect: 1 pass, 0 fail
If stuck: Phase 29 already stops the countdown and allows one revive; do not rebuild either.

### P092.19  Double the coins for a watched ad   [SOL] [T1]
Goal:   runDouble adds the mission coins once, only on an earned ad, and main.ts uses it for double coins.
Read:   src/app/adstart.ts, src/app/economy.ts, src/web/main.ts
Change: src/app/adstart.ts, src/web/main.ts, test/app/ads.test.ts
Do:     1. Write the test "ad double: earned adds the coins once and a second tap adds nothing". 2. Add runDouble(ads, save, earned, alreadyDoubled) using doubleCoins only on an earned answer. 3. Assert closed and unavailable add nothing. 4. In main.ts call it through showQuiet from the existing hook and save at once.
Check:  npm run test:one -- "ad double"
Expect: 1 pass, 0 fail
If stuck: Leaving and re-entering the result screen must not offer the same coins again.

### P092.20  Hide reward buttons when no ad is ready   [SOL] [T1]
Goal:   rewardHooks says no when no rewarded ad is ready, and main.ts feeds both reward buttons from it.
Read:   src/app/screens.ts, src/platform/ads.ts
Change: src/app/adstart.ts, src/web/main.ts, test/app/ads.test.ts
Do:     1. Write the test "ad hidden: not ready hides revive and double coins". 2. Add rewardHooks(ads) returning adReady and offerDouble from isReady rewarded. 3. In main.ts pass adReady to shouldOffer and give onDouble only when offerDouble, on every draw. 4. In the same test assert main.ts text calls rewardHooks.
Check:  npm run test:one -- "ad hidden"
Expect: 1 pass, 0 fail
If stuck: A hidden button that still answers touches is worse than a visible one.

### P092.21  Use test ad ids in debug builds   [SOL] [T1]
Goal:   adIds returns Google sample ids in debug and the owner's ids otherwise, and the Android object defaults to debug.
Read:   docs/ADS.md, tools/build.ts
Change: src/platform/ad-ids.ts, src/platform/ads-android.ts, test/app/ads.test.ts
Do:     1. Write the test "ad ids: debug returns only the sample test ids". 2. Add adIds(debug) with the published sample rewarded and full-screen ids for debug. 3. Put the owner's two unit ids from docs/ADS.md in the release branch. 4. Make androidAds take debug, true by default; phase 100 passes false for release.
Check:  npm run test:one -- "ad ids"
Expect: 1 pass, 0 fail
If stuck: Watching your own live ads during testing can get the account suspended.

### P092.22  Guard the release build against wrong ids   [ASTRA] [T1]
Goal:   Debug builds use the sample app id and release builds the owner's, and the check script confirms it.
Read:   docs/ADS.md, android/app/build.gradle, android/app/src/main/AndroidManifest.xml
Change: android/app/build.gradle, android/app/src/main/AndroidManifest.xml, tools/android-check.ts
Do:     1. Set the app id from a gradle placeholder: sample id for debug, owner's id for release. 2. Make tools/android-check.ts require debug to equal the sample and release to differ from it. 3. Fail if the manifest hard-codes an app id. 4. Run node tools/android-check.ts.
Check:  node tools/android-check.ts
Expect: It prints "ads ids ok" among the other lines and exits with code 0.
If stuck: The manifest app id and the unit ids must switch together.

### P092.23  Test every ad rule together   [SOL] [T1]
Goal:   One table test shows that changing any single fact from an allowed state gives the right answer.
Read:   src/app/adrules.ts, test/app/ads.test.ts
Change: test/app/ads.test.ts, src/app/adrules.ts
Do:     1. Write the test "ad table: each rule alone blocks an otherwise allowed state". 2. Start from one allowed AdState. 3. Add one row each for mission 3, trigger, third press, gap and the three screens. 4. Add the edge rows at exactly 90 seconds and the sixth press.
Check:  npm run test:one -- "ad table"
Expect: 1 pass, 0 fail
If stuck: If the base state is not allowed, every row passes for the wrong reason.

### P092.24  Send non-personalised requests under 18   [ASTRA] [T1]
Goal:   Only an adult who chose personalised ads gets them; everyone else gets non-personalised requests, reloads included.
Read:   src/app/age.ts, src/platform/ads-android.ts, src/web/main.ts
Change: src/app/age.ts, src/web/main.ts, test/app/ads.test.ts
Do:     1. Write the test "ads age: under 18 or unknown forces non-personalised". 2. Add requestPersonal(save, year): true only when isAdult and adsPersonal are both true. 3. In main.ts pass requestPersonal of the current save to startAds and every load call. 4. Test a fake plugin: the reload after a show keeps the last flag; main.ts text calls requestPersonal.
Check:  npm run test:one -- "ads age"
Expect: 1 pass, 0 fail
If stuck: If the reload forgets the flag, ads-android.ts needs a fix: stop and name it.

### P092.25  Phase gate: converge and tick the success list   [SOL] [T2]
Goal:   Every success line of phase 92 points at code or a test, and the phase is marked Converged.
Read:   specs/P092/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P092/tasks.md
Do:     1. Walk each success line in specs/P092/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
