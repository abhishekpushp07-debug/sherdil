Converged 2026-12-22

# P080 Dukaan (shop): tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P080.01 [SOL] [T1] Turn the shop table into one item list
- [x] P080.02 [SOL] [T1] Count stars and name each item state
- [x] P080.03 [SOL] [T1] Add the shop words in three languages (repaired)
- [x] P080.04 [SOL] [T1] Draw the shop header and tabs
- [x] P080.05 [SOL] [T1] Lay out the item grid
- [x] P080.06 [SOL] [T1] Draw tiles and select one by touch
- [x] P080.07 [SOL] [T1] Show the soldier wearing the selection
- [x] P080.08 [SOL] [T1] Buy an item with coins
- [x] P080.09 [SOL] [T1] Take a star item when stars suffice
- [x] P080.10 [SOL] [T1] Ask before spending coins (repaired)
- [x] P080.11 [SOL] [T1] Buy from the screen and save it (repaired)
- [x] P080.12 [SOL] [T1] Wear an owned item
- [x] P080.13 [SOL] [T1] Make the main button wear and save (repaired)
- [x] P080.14 [SOL] [T1] Keep owned items across restarts
- [x] P080.15 [SOL] [T1] Refuse to buy the same item twice
- [x] P080.16 [SOL] [T1] Never let coins go below zero
- [x] P080.17 [SOL] [T1] Test buying all twenty-six items
- [x] P080.18 [SOL] [T1] Test the shop edge cases
- [x] P080.19 [SOL] [T1] Play the buy sound on success (repaired)
- [x] P080.20 [SOL] [T1] Play locked and say why (repaired)
- [x] P080.26 [SOL] [T1] Name the mission settlement earnings in code and checks
- [x] P080.30 [SOL] [T1] Keep tutorial and mission route checks aligned with the earnings summary
- [x] P080.21 [ASTRA] [T1] Fail the build on any payment word
- [x] P080.22 [SOL] [T1] Check shop spends only coins and stars
- [x] P080.23 [SOL] [T5] Fit shop text in three languages
- [x] P080.31 [SOL] [T1] Publish the fitted kit only after verifying the save and backup
- [x] P080.27 [SOL] [T1] Open and preview the live shop
- [x] P080.32 [SOL] [T1] Connect shop input, durable gear, shared WebGL preview and one-shot sound cues
- [x] P080.28 [SOL] [T1] Persist confirmed shop actions
- [x] P080.29 [SOL] [T1] Announce shop actions and expire notices
- [x] P080.24 [SOL] [T5] Walk through buying and wearing once
- [x] P080.33 [SOL] [T1] Pause hidden shop previews through the platform adapter
- [x] P080.25 [SOL] [T2] Phase gate: prove phase 80 is done

### P080.01  Turn the shop table into one item list   [SOL] [T1]
Goal:   All 26 items are one typed list with unique ids.
Read:   design/shop.json
Change: src/app/shop.ts, test/app/shop.test.ts
Do:     1. Write the test "shop: 26 items with unique ids". 2. Define Tab as uniforms, guns or helmets, and ItemId as tab, colon, row id. 3. Add ShopItem with id, tab, name, coins and stars. 4. Build ITEMS from the table in table order.
Check:  npm run test:one -- "shop: 26 items with"
Expect: 1 pass, 0 fail
If stuck: Ids such as snow and gold repeat across tabs, so the tab must be part of the id.

### P080.02  Count stars and name each item state   [SOL] [T1]
Goal:   A pure function says whether an item is worn, owned, buyable, short of coins or locked.
Read:   src/app/shop.ts, src/app/save.ts
Change: src/app/shop.ts, test/app/shop.test.ts
Do:     1. Write the test "shop: item state covers five cases". 2. Add totalStars(save) summing the best stars of all missions. 3. Add itemState(save, itemId) returning a union by kind. 4. Treat items with zero coins and zero stars as owned.
Check:  npm run test:one -- "shop: item state covers"
Expect: 1 pass, 0 fail
If stuck: A star item with enough stars is claimable, not already owned.

### P080.03  Add the shop words in three languages   [SOL] [T1]
Goal:   Tabs, buttons and messages have shop words in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts
Change: design/data.json, src/core/data/strings.ts, test/app/shop-words.test.ts
Do:     1. Write the test "shop: words exist in three languages" listing every new shop key. 2. Add keys for the three tab names, buy, take, wear, worn, confirm and cancel. 3. Add keys for not enough coins and stars needed. 4. Write each as Hinglish, Hindi, English and keep labels short.
Check:  npm run test:one -- "shop: words exist"
Expect: 1 pass, 0 fail
If stuck: Item names come from the shop table, so add no string rows for them.

### P080.04  Draw the shop header and tabs   [SOL] [T1]
Goal:   The shop shows coins, stars and three tabs, and a tap switches tab.
Read:   design/screens.json, src/web/main.ts, src/app/shop.ts
Change: src/app/shop-screen.ts, test/app/shop-screen.test.ts, src/web/main.ts
Do:     1. Write the test "shop screen: a tab tap changes the tab", also recording coins, stars and three tabs, and main.ts registration. 2. Add a shop screen state with tab and selected item. 3. Draw coins, total stars and three tabs from the screen list. 4. Register the screen so the Dukaan button opens it and back returns home.
Check:  npm run test:one -- "shop screen: a tab tap"
Expect: 1 pass, 0 fail
If stuck: Use the per-screen controller the screen system already has.

### P080.05  Lay out the item grid   [SOL] [T1]
Goal:   A pure function places each tab of items in three columns.
Read:   design/screens.json, src/app/shop-screen.ts
Change: src/app/shop-screen.ts, test/app/shop-screen.test.ts
Do:     1. Write the test "shop screen: grid has three columns". 2. Add gridBoxes(items) returning one box per item, 200 wide and 150 high. 3. Start inside the grid area from the screen list. 4. Check that twelve uniforms fit and no two boxes overlap.
Check:  npm run test:one -- "shop screen: grid has"
Expect: 1 pass, 0 fail
If stuck: The design says 190 high, but four uniform rows only fit the 620 px area at 150.

### P080.06  Draw tiles and select one by touch   [SOL] [T1]
Goal:   Each tile shows name, cost or state, and a tap selects it.
Read:   src/app/shop-screen.ts, src/app/shop.ts
Change: src/app/shop-screen.ts, test/app/shop-screen.test.ts
Do:     1. Write the test "shop screen: a tile tap selects the item", also checking the drawn name and cost or state. 2. Draw name and either coins, stars needed, Owned or Worn from itemState. 3. Highlight the selected tile with a thick border. 4. Hit test with the same boxes used for drawing.
Check:  npm run test:one -- "shop screen: a tile tap"
Expect: 1 pass, 0 fail
If stuck: Mark locked tiles with a lock shape as well as a darker colour.

### P080.07  Show the soldier wearing the selection   [SOL] [T1]
Goal:   The preview changes as soon as a tile is tapped, without buying.
Read:   src/render/look.ts, src/app/shop-screen.ts
Change: src/app/shop-screen.ts, test/app/shop-screen.test.ts
Do:     1. Write the test "shop screen: preview uses the selected item", also checking the draw uses those colours and saved wearing is unchanged. 2. Add previewWearing(wearing, itemId) that swaps one of the three parts. 3. Draw it with the existing six times preview. 4. Leave the saved wearing unchanged.
Check:  npm run test:one -- "shop screen: preview uses"
Expect: 1 pass, 0 fail
If stuck: Return a new object, or tapping tiles would silently change what is worn.

### P080.08  Buy an item with coins   [SOL] [T1]
Goal:   A pure buy function takes the coins and adds the item to owned.
Read:   src/app/shop.ts, src/app/save.ts
Change: src/app/shop.ts, test/app/shop.test.ts
Do:     1. Write the test "shop: buy takes coins and owns the item". 2. Add buy(save, itemId) returning ok with a new save, or a named refusal. 3. Subtract the cost and add the row id to the matching owned list. 4. Leave the given save unchanged.
Check:  npm run test:one -- "shop: buy takes coins"
Expect: 1 pass, 0 fail
If stuck: The save stores plain row ids, without the tab part.

### P080.09  Take a star item when stars suffice   [SOL] [T1]
Goal:   Star-gated items are taken free once the total reaches the number.
Read:   src/app/shop.ts
Change: src/app/shop.ts, test/app/shop.test.ts
Do:     1. Write the test "shop: star gate at exactly the number". 2. In buy, own a star item when total stars reach its number. 3. Refuse with need-stars one star earlier. 4. Never subtract coins or stars for it.
Check:  npm run test:one -- "shop: star gate at"
Expect: 1 pass, 0 fail
If stuck: Stars are a threshold and are never spent.

### P080.10  Ask before spending coins   [SOL] [T1]
Goal:   Tapping buy opens a confirm box, and only yes spends the coins.
Read:   src/app/shop-screen.ts, src/app/shop.ts
Change: src/app/shop-flow.ts, test/app/shop-flow.test.ts
Do:     1. Write the test "shop screen: cancel keeps the coins". 2. Add a confirm state to the screen holding the item id. 3. Show the item name, cost, confirm and cancel. 4. Back key and cancel close the box without buying.
Check:  npm run test:one -- "shop screen: cancel keeps"
Expect: 1 pass, 0 fail
If stuck: While the box is open, taps on tiles behind it must do nothing.

### P080.11  Buy from the screen and save it   [SOL] [T1]
Goal:   Confirming buys the item, saves at once and updates the coin count.
Read:   src/app/shop-screen.ts, src/app/shop.ts, src/app/save.ts
Change: src/app/shop-flow.ts, test/app/shop-flow.test.ts
Do:     1. Write the test "shop screen: confirm writes the save", also checking the coin count and a star item claim. 2. On confirm call buy and write the new save. 3. Claim star items directly from the button, with no confirm box. 4. Refresh the tile states and coin bar.
Check:  npm run test:one -- "shop screen: confirm writes"
Expect: 1 pass, 0 fail
If stuck: Write the save right away, not through the delayed writer alone.

### P080.12  Wear an owned item   [SOL] [T1]
Goal:   A pure wear function changes one worn part, only if the item is owned.
Read:   src/app/shop.ts, src/app/save.ts
Change: src/app/shop.ts, test/app/shop.test.ts
Do:     1. Write the test "shop: wear refuses an item not owned". 2. Add wear(save, itemId) returning ok with a new save, or not-owned. 3. Change only the matching uniform, gun or helmet field. 4. Check that wearing a free item works on a new save.
Check:  npm run test:one -- "shop: wear refuses an"
Expect: 1 pass, 0 fail
If stuck: The wearing fields are singular names while the tab names are plural.

### P080.13  Make the main button wear and save   [SOL] [T1]
Goal:   The bottom button says Buy, Take, Wear or Worn to match the item.
Read:   src/app/shop-screen.ts, src/app/shop.ts
Change: src/app/shop-flow.ts, test/app/shop-flow.test.ts
Do:     1. Write the test "shop screen: button label follows the state". 2. Choose the button text from itemState of the selection. 3. On Wear call wear and write the save. 4. Show Worn as a button that does nothing.
Check:  npm run test:one -- "shop screen: button label"
Expect: 1 pass, 0 fail
If stuck: With nothing selected, hide the button.

### P080.14  Keep owned items across restarts   [SOL] [T1]
Goal:   Bought and worn items are still there after closing the game.
Read:   src/app/save.ts, src/app/shop.ts
Change: test/app/shop.test.ts, src/app/save.ts
Do:     1. Write the test "shop: owned and worn survive a reload", also loading an unowned worn id as the default. 2. Buy and wear one item in each tab, then write and load with fake storage. 3. Fix validation only if it drops an owned id. 4. Make a worn id that is not owned fall back to the default.
Check:  npm run test:one -- "shop: owned and worn"
Expect: 1 pass, 0 fail
If stuck: Load must keep the free first item in each list.

### P080.15  Refuse to buy the same item twice   [SOL] [T1]
Goal:   A second buy changes nothing and takes no coins.
Read:   src/app/shop.ts
Change: src/app/shop.ts, test/app/shop.test.ts
Do:     1. Write the test "shop: second buy is refused". 2. Return refusal kind owned when the id is already in the list. 3. Check coins and the owned list stay the same.
Check:  npm run test:one -- "shop: second buy is"
Expect: 1 pass, 0 fail
If stuck: Check ownership before coins, so the message is correct when coins are low.

### P080.16  Never let coins go below zero   [SOL] [T1]
Goal:   Buying with one coin too few is refused and coins stay as they were.
Read:   src/app/shop.ts, src/app/save.ts
Change: src/app/shop.ts, test/app/shop.test.ts
Do:     1. Write the test "shop: one coin short is refused". 2. Refuse with no-coins when coins are less than the cost. 3. Check exactly enough coins leaves zero. 4. Treat a broken coin number as zero.
Check:  npm run test:one -- "shop: one coin short"
Expect: 1 pass, 0 fail
If stuck: Compare before subtracting; do not subtract and then clamp, which gives items away.

### P080.17  Test buying all twenty-six items   [SOL] [T1]
Goal:   A table test buys or takes every item and checks the exact cost.
Read:   src/app/shop.ts, design/shop.json
Change: test/app/shop.test.ts
Do:     1. Write the test "shop: all 26 items can be had". 2. Start with plenty of coins and stars and loop over every item. 3. Check the coin change equals the table cost and the item can be worn. 4. Check the same item with nothing is refused unless free.
Check:  npm run test:one -- "shop: all 26 items"
Expect: 1 pass, 0 fail
If stuck: Sixty stars is the most the twenty story missions can give.

### P080.18  Test the shop edge cases   [SOL] [T1]
Goal:   Unknown ids and odd saves are refused without a crash.
Read:   src/app/shop.ts, src/app/save.ts
Change: src/app/shop.ts, test/app/shop.test.ts
Do:     1. Write the test "shop: unknown id and empty save are safe". 2. Refuse an unknown id with kind unknown. 3. Check an id with the wrong tab is unknown. 4. Check a star item stays takeable even with zero coins.
Check:  npm run test:one -- "shop: unknown id and"
Expect: 1 pass, 0 fail
If stuck: The id comes from the screen, but the function must still not trust it.

### P080.19  Play the buy sound on success   [SOL] [T1]
Goal:   A successful buy or take reports the buy sound once, and main.ts plays it.
Read:   src/audio/sfx.ts, src/app/shop-screen.ts, src/web/main.ts
Change: src/app/shop-flow.ts, test/app/shop-flow.test.ts
Do:     1. Write the test "shop screen: buy plays buy once", also checking main.ts passes the reported name to uiSound. 2. Have the screen report a sound name with each action result. 3. In main.ts play whatever sound name the shop screen reports, through uiSound. 4. Keep the ordinary tap sound on wear.
Check:  npm run test:one -- "shop screen: buy plays"
Expect: 1 pass, 0 fail
If stuck: Do not play tap and buy together for one press.

### P080.20  Play locked and say why   [SOL] [T1]
Goal:   A refused press plays the locked sound and shows the reason.
Read:   src/app/shop-screen.ts, src/app/shop.ts
Change: src/app/shop-flow.ts, test/app/shop-flow.test.ts
Do:     1. Write the test "shop screen: locked item plays locked", also checking the reason line for two seconds and an unchanged save. 2. On a locked or short-of-coins press play locked. 3. Show the not enough coins or stars needed line for two seconds. 4. Change nothing in the save.
Check:  npm run test:one -- "shop screen: locked item"
Expect: 1 pass, 0 fail
If stuck: The player may still preview a locked item.

### P080.21  Fail the build on any payment word   [ASTRA] [T1]
Goal:   A named test fails when any file under src or design holds a payment word.
Read:   tools/constitution-check.ts, test/app/constitution.test.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: payment words are flagged": a planted word is found and src and design are clean. 2. List billing, payment, purchase, upi, paywall, rupee and the rupee sign, matching whole words only. 3. Scan all files under src and design, ignoring case, and report file and line. 4. If a real file is hit, stop and report it.
Check:  npm run test:one -- "constitution: payment words"
Expect: 1 pass, 0 fail
If stuck: Match whole words, or ordinary words containing upi will be flagged.

### P080.22  Check shop spends only coins and stars   [SOL] [T1]
Goal:   A test proves the shop touches coins, owned and worn, and nothing else.
Read:   src/app/shop.ts, src/app/save.ts, docs/IZZAT.md
Change: test/app/shop.test.ts
Do:     1. Write the test "shop: buying changes only coins and owned". 2. Compare every other save field before and after a buy. 3. Do the same for wear, where only wearing changes. 4. Check no item row has any strength or speed field.
Check:  npm run test:one -- "shop: buying changes only"
Expect: 1 pass, 0 fail
If stuck: This is rule nine: nothing bought makes the soldier stronger.

### P080.23  Fit shop text in three languages   [SOL] [T5]
Goal:   Every shop label stays inside its box in all languages.
Read:   src/app/shop-screen.ts, design/screens.json, src/core/data/strings.ts
Change: src/app/shop-screen.ts, src/core/data/strings.ts
Do:     1. Run the game and open each tab in each language. 2. Use the existing shrink and wrap text helper on tile names and buttons. 3. Shorten a label only if it still overflows. 4. Check the confirm box too.
Check:  LOOK: run npm run build, open Dukaan in each of the three languages: every tile name and button stays inside its box.
Expect: three tabs with no text outside its box
If stuck: Twelve uniforms make the longest grid, so check the last row first.

### P080.24  Walk through buying and wearing once   [SOL] [T5]
Goal:   A full buy, wear and mission shows the new look.
Read:   src/app/shop-screen.ts, src/web/main.ts
Change: src/app/shop-screen.ts, src/web/main.ts
Do:     1. Set coins to 1000 with the development save import. 2. Buy the snow uniform, wear it and start mission 1. 3. Reload the page and check it is still worn. 4. Fix only what fails in this walk.
Check:  LOOK: run npm run build, buy and wear Barfila Safed, reload, start mission 1: the soldier is white and coins fell by 500.
Expect: a white uniform in the mission and coins lower by 500
If stuck: If coins cannot be set for testing, earn them or import an edited save.

### P080.25  Phase gate: prove phase 80 is done   [SOL] [T2]
Goal:   Every success line of the spec points at code or a test, and the phase is marked Converged.
Read:   specs/P080/spec.md, specs/P080/tasks.md
Change: specs/P080/tasks.md
Do:     1. Walk the success list of the spec and point at the code or test for each line. 2. Append any missing work as new lines at the end of the tasks file. 3. Mark the phase Converged with today's date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; add new ones after the last.

### P080.26  Name the mission settlement earnings in code and checks   [SOL] [T1]
Goal:   Keep the coin calculation separate from store operations.
Read:   src/web/main.ts, src/web/outcome.ts, test/app/economy.test.ts
Change: src/web/main.ts, src/web/outcome.ts, test/app/economy.test.ts
Do:     Rename the mission balance locally, then exercise coin ordering.
Check:  node --test test/app/economy.test.ts
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P080.30  Keep tutorial and mission route checks aligned with the earnings summary   [SOL] [T1]
Goal:   Keep the route and tutorial assertions current with the mission earnings variable.
Read:   test/app/brief.test.ts, test/app/tutorial.test.ts
Change: test/app/brief.test.ts, test/app/tutorial.test.ts
Do:     Verify the order from the result through the tutorial snapshot.
Check:  node --test test/app/brief.test.ts test/app/tutorial.test.ts
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P080.31  Publish the fitted kit only after verifying the save and backup   [SOL] [T1]
Goal:   Protect the current balance against rejected writes.
Read:   src/platform/storage.ts, test/app/storage.test.ts
Change: src/platform/storage.ts, test/app/storage.test.ts
Do:     Hold the selected kit aside until the backup and save have been verified.
Check:  npm run test:one -- "storage: fitting room commits"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P080.27  Open and preview the live shop   [SOL] [T1]
Goal:   Preview selections without changing a save.
Read:   src/app/shop-controller.ts, test/app/shop-controller.test.ts
Change: src/app/shop-controller.ts, test/app/shop-controller.test.ts
Do:     Check individual tile, tab and back actions.
Check:  npm run test:one -- "shop controller: opens and previews"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P080.32  Connect shop input, durable gear, shared WebGL preview and one-shot sound cues   [SOL] [T1]
Goal:   Open the interactive shop from Chowki.
Read:   src/web/main.ts
Change: src/web/main.ts
Do:     Check the live input route, WebGL preview, write callback and one-shot audio.
Check:  LOOK: inspect the controller and its preview in a live browser.
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P080.28  Persist confirmed shop actions   [SOL] [T1]
Goal:   A canceled selection must leave the player balance untouched.
Read:   src/app/shop-controller.ts, test/app/shop-controller.test.ts
Change: src/app/shop-controller.ts, test/app/shop-controller.test.ts
Do:     Exercise the controller modal, then accept and wear once.
Check:  npm run test:one -- "shop controller: saves confirmed"
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

### P080.29  Announce shop actions and expire notices   [SOL] [T1]
Goal:   Only the chosen cue plays, and the lock notice clears when a player waits.
Read:   src/app/shop-controller.ts, test/app/shop-controller.test.ts
Change: src/app/shop-controller.ts, test/app/shop-controller.test.ts
Do:     Check cancellation, idle expiry, leave and the success cue.
Check:  node --test test/app/shop-controller.test.ts
Expect: All checks pass
If stuck: Keep the same indicators in both game views.

## Verification

- The catalogue and unlock loops in test/app/shop.test.ts exercise the 26 pieces, including the star thresholds. test/app/shop-screen.test.ts checks the previews and labels.
- test/app/shop-flow.test.ts and test/app/shop-controller.test.ts cover ownership, affordability, confirmation and cancellation. The save adapter verifies the write before publishing it.
- In Chromium at 360 × 640, cancelling left 950 coins. Buying Barfila Safed left 450. After Wear and a cold reload the white kit appeared in Mission 1 with 450 coins remaining. Checked all three tabs and the live WebGL preview.
- test/app/shop-words.test.ts checks the vocabulary. The only spending path is the local coin balance. Appearance choices leave simulation statistics alone.

### P080.33  Pause hidden shop previews through the platform adapter   [SOL] [T1]
Goal:   Use the shared valley surface to check page visibility.
Read:   src/web/valley.ts, src/platform/valleySurface.ts
Change: src/web/valley.ts, src/platform/valleySurface.ts
Do:     Expose visibility in the adapter and use it before requesting more frames.
Check:  node tools/constitution-check.ts
Expect: Constitution checks pass
If stuck: Keep the same indicators in both game views.
