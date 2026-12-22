Converged 2026-12-22

# P078 Uniforms, gun colours and helmets: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P078.01 [SOL] [T1] Define the Look type and default
- [x] P078.02 [SOL] [T1] Read the twelve uniforms from the table
- [x] P078.03 [SOL] [T1] Read the eight gun colours
- [x] P078.04 [SOL] [T1] Build a look from what is worn
- [x] P078.05 [SOL] [T1] Let drawSoldier take the uniform colours
- [x] P078.06 [SOL] [T1] Draw the rifle in the gun colour
- [x] P078.07 [SOL] [T1] Draw the standard and net helmets
- [x] P078.08 [SOL] [T1] Draw the snow cover and goggles helmets
- [x] P078.09 [SOL] [T1] Draw the stripe and gold helmets
- [x] P078.10 [SOL] [T1] Place the shoulder patch by facing
- [x] P078.11 [SOL] [T1] Draw the patch upright, saffron on top
- [x] P078.12 [SOL] [T1] Keep the saathi band visible
- [x] P078.13 [SOL] [T1] Pass the look through drawWorld
- [x] P078.14 [SOL] [T1] Use the saved choice in the game (repaired)
- [x] P078.15 [SOL] [T1] Add a six times size preview
- [x] P078.16 [SOL] [T0] Photograph the twelve uniforms
- [x] P078.17 [SOL] [T0] Photograph guns and helmets too
- [x] P078.18 [SOL] [T5] Make one sheet of all looks
- [x] P078.19 [SOL] [T5] Look for pale looks lost on snow
- [x] P078.20 [SOL] [T5] Check the patch and helmets close up
- [x] P078.21 [SOL] [T1] Check every item id has a drawing
- [x] P078.22 [SOL] [T1] Keep story pictures unchanged
- [x] P078.23 [SOL] [T1] Make sure looks never change the rules
- [x] P078.24 [SOL] [T5] Write the looks guide note
- [x] P078.25 [SOL] [T2] Phase gate: prove phase 78 is done

### P078.01  Define the Look type and default   [SOL] [T1]
Goal:   A soldier look is one small piece of data, and the default matches today.
Read:   src/render/draw.ts, design/shop.json
Change: src/render/look.ts, test/app/look.test.ts
Do:     1. Write the test "look: default is jungle, steel and standard". 2. Add Look with body, dark, gun, helmet and a patch yes or no. 3. Define HelmetId as a union of the six helmet ids. 4. Export DEFAULT_LOOK with the colours the soldier is drawn with now.
Check:  npm run test:one -- "look: default is jungle"
Expect: 1 pass, 0 fail
If stuck: The patch field is extra, because one uniform differs from jungle only by its patch.

### P078.02  Read the twelve uniforms from the table   [SOL] [T1]
Goal:   Each uniform id gives its two colours from the shop table.
Read:   design/shop.json, src/render/look.ts
Change: src/render/look.ts, test/app/look.test.ts
Do:     1. Write the test "look: twelve uniforms with valid colours". 2. Import the shop table as data. 3. Add uniformColours(id) returning body and dark with a leading hash mark. 4. Set patch true only for the uniform with id patch. 5. Check that all twelve colour pairs are six hex digits.
Check:  npm run test:one -- "look: twelve uniforms"
Expect: 1 pass, 0 fail
If stuck: The table stores six hex digits without the hash mark.

### P078.03  Read the eight gun colours   [SOL] [T1]
Goal:   Each gun id gives its colour from the shop table.
Read:   design/shop.json, src/render/look.ts
Change: src/render/look.ts, test/app/look.test.ts
Do:     1. Write the test "look: eight gun colours". 2. Add gunColour(id) returning the colour with a leading hash mark. 3. Return the steel colour for an id that is not in the table. 4. Check all eight ids in the test.
Check:  npm run test:one -- "look: eight gun colours"
Expect: 1 pass, 0 fail
If stuck: Some ids such as snow exist in more than one list, so search only the guns list.

### P078.04  Build a look from what is worn   [SOL] [T1]
Goal:   The three worn ids turn into one look, and bad ids fall back to defaults.
Read:   src/render/look.ts, src/app/save.ts
Change: src/render/look.ts, test/app/look.test.ts
Do:     1. Write the test "look: unknown ids fall back to default". 2. Add lookFor(wearing) taking the uniform, gun and helmet ids. 3. Fall back separately for each part that is unknown. 4. Check one fully valid choice and one with all three wrong.
Check:  npm run test:one -- "look: unknown ids fall"
Expect: 1 pass, 0 fail
If stuck: The render folder must not import from the app folder, so accept a plain object.

### P078.05  Let drawSoldier take the uniform colours   [SOL] [T1]
Goal:   drawSoldier takes a whole look and uses its colours for body, pack and helmet.
Read:   src/render/draw.ts, src/render/look.ts
Change: src/render/draw.ts, test/app/fake-canvas.ts, test/app/look.test.ts
Do:     1. Write the test "look: drawSoldier fills with look colours" using a fake canvas that records colours. 2. Widen the uniform argument drawSoldier already has to Partial<Look>, filling gaps from DEFAULT_LOOK. 3. Use body and dark where the olive colours are used now. 4. Leave the casualty sign colours unchanged.
Check:  npm run test:one -- "look: drawSoldier fills"
Expect: 1 pass, 0 fail
If stuck: Phase 39 added the uniform argument and tools/peek.ts passes body and dark, so those calls must still compile.

### P078.06  Draw the rifle in the gun colour   [SOL] [T1]
Goal:   The rifle line takes the colour chosen for the gun.
Read:   src/render/draw.ts, test/app/fake-canvas.ts
Change: src/render/draw.ts, test/app/look.test.ts
Do:     1. Write the test "look: the rifle uses the gun colour". 2. Use look.gun for the rifle line inside drawSoldier. 3. Check that enemy guns keep their own colour. 4. Add a thin dark edge so pale gun colours show on snow.
Check:  npm run test:one -- "look: the rifle uses"
Expect: 1 pass, 0 fail
If stuck: Only the soldier rifle changes; enemies share the palette gun colour.

### P078.07  Draw the standard and net helmets   [SOL] [T1]
Goal:   The helmet shape is chosen by id, and the net helmet has crossed lines.
Read:   src/render/draw.ts, src/render/look.ts
Change: src/render/draw.ts, test/app/look.test.ts
Do:     1. Write the test "look: net helmet draws crossed lines". 2. Move helmet drawing into drawHelmet(c, look) with a switch on the helmet id. 3. Keep the standard case exactly as it looks today. 4. Add the net case with two pairs of thin crossed lines inside the helmet.
Check:  npm run test:one -- "look: net helmet draws"
Expect: 1 pass, 0 fail
If stuck: Use no default branch, so a missing helmet id fails typecheck.

### P078.08  Draw the snow cover and goggles helmets   [SOL] [T1]
Goal:   A white cap and a pair of goggles are easy to tell apart.
Read:   src/render/draw.ts, src/render/look.ts
Change: src/render/draw.ts, test/app/look.test.ts
Do:     1. Write the test "look: snow cover and goggles differ". 2. Add the snowcover case: a white cap over most of the helmet with a dark rim. 3. Add the goggles case: two small round lenses on the front edge. 4. The front of the soldier points to plus x.
Check:  npm run test:one -- "look: snow cover and"
Expect: 1 pass, 0 fail
If stuck: Shapes under 2 px vanish on a phone, so keep every detail at least that big.

### P078.09  Draw the stripe and gold helmets   [SOL] [T1]
Goal:   A yellow stripe helmet and a gold helmet complete the six.
Read:   src/render/draw.ts, design/shop.json
Change: src/render/draw.ts, test/app/look.test.ts
Do:     1. Write the test "look: stripe and gold use their colours". 2. Add the stripe case with one yellow band from front to back. 3. Add the gold case filled with gold, with a small white shine dot. 4. Check in the test that all six ids draw without error.
Check:  npm run test:one -- "look: stripe and gold"
Expect: 1 pass, 0 fail
If stuck: The gold helmet colour must not depend on the uniform colours.

### P078.10  Place the shoulder patch by facing   [SOL] [T1]
Goal:   A pure function finds the left shoulder for any facing.
Read:   src/render/look.ts
Change: src/render/look.ts, test/app/look.test.ts
Do:     1. Write the test "look: patch sits on the left shoulder". 2. Add patchRect(x, y, face) returning a box 7 wide and 5 high. 3. Centre it 3 px forward and 9 px to the left of the body centre. 4. Check facings right, up, left and down.
Check:  npm run test:one -- "look: patch sits on"
Expect: 1 pass, 0 fail
If stuck: The y axis grows downward, so left of a soldier facing plus x is minus y.

### P078.11  Draw the patch upright, saffron on top   [SOL] [T1]
Goal:   The patch uniform shows a small upright Tiranga, saffron always on top.
Read:   src/render/draw.ts, src/render/look.ts, docs/IZZAT.md
Change: src/render/draw.ts, test/app/look.test.ts
Do:     1. Write the test "look: patch bands are saffron, white, green from top". 2. After the rotated body is drawn, draw the patch in screen space when look.patch is true. 3. Fill three flat bands inside the 7 by 5 box. 4. Never rotate the patch with the soldier.
Check:  npm run test:one -- "look: patch bands are"
Expect: 1 pass, 0 fail
If stuck: Bands of 2, 1 and 2 px fit the 5 px height without blurred edges.

### P078.12  Keep the saathi band visible   [SOL] [T1]
Goal:   Saathi wear the chosen look and still show their role colour.
Read:   src/render/draw.ts
Change: src/render/draw.ts, test/app/look.test.ts
Do:     1. Write the test "look: saathi keep the band on any uniform". 2. Draw the band after the uniform, helmet and patch. 3. Move nothing about the band position or size. 4. Check all four band colours with the patch uniform.
Check:  npm run test:one -- "look: saathi keep the"
Expect: 1 pass, 0 fail
If stuck: The white band must stay visible on white uniforms thanks to its dark edge.

### P078.13  Pass the look through drawWorld   [SOL] [T1]
Goal:   The player and saathi are drawn in the chosen look during a mission.
Read:   src/render/draw.ts
Change: src/render/draw.ts, test/app/look.test.ts
Do:     1. Write the test "look: drawWorld dresses soldier and saathi". 2. Widen the uniform argument drawWorld already has to Partial<Look>, filling gaps from DEFAULT_LOOK. 3. Give it to the player and every saathi. 4. Keep waiting casualties in the default look.
Check:  npm run test:one -- "look: drawWorld dresses"
Expect: 1 pass, 0 fail
If stuck: Casualties are drawn by the goal marks code with the same function.

### P078.14  Use the saved choice in the game   [SOL] [T1]
Goal:   The game loop builds a look from the saved wearing ids and passes it to drawWorld.
Read:   src/app/loop.ts, src/render/look.ts, src/app/save.ts
Change: src/web/main.ts, test/app/look.test.ts, test/app/uniform.test.ts
Do:     1. Write the test "look: the game passes the saved look", reading loop.ts for lookFor(save.wearing and no uniformColors call. 2. Build the look once with lookFor from the saved wearing ids when a mission starts. 3. Replace the uniformColors argument in the drawWorld call with that look. 4. Do not build the look again on every frame.
Check:  npm run test:one -- "look: the game passes"
Expect: 1 pass, 0 fail
If stuck: Phase 39 passes uniformColors from loop.ts; replace it, do not pass both.

### P078.15  Add a six times size preview   [SOL] [T1]
Goal:   One function draws a large soldier in any look for shop and tools.
Read:   src/render/draw.ts, src/render/look.ts
Change: src/render/draw.ts, test/app/look.test.ts
Do:     1. Write the test "look: preview scales by six". 2. Add drawPreview(c, x, y, look) that saves, moves, scales by 6 and restores. 3. Draw the soldier facing up without a band. 4. Check that the context is restored afterwards.
Check:  npm run test:one -- "look: preview scales by"
Expect: 1 pass, 0 fail
If stuck: Scale the context instead of copying the drawing code with bigger numbers.

### P078.16  Photograph the twelve uniforms   [SOL] [T0]
Goal:   The picture tool writes one large image for every uniform.
Read:   tools/shots.ts, src/render/look.ts, design/shop.json
Change: tools/shots.ts
Do:     1. Add a looks section to the picture tool that runs when asked for looks. 2. Draw each uniform with drawPreview on snow, 200 by 200. 3. Name each file look_uniforms_ followed by the id. 4. Print how many files were written.
Check:  node tools/shots.ts looks
Expect: a line saying 12 uniform pictures were written
If stuck: The existing sprite helper scales by three, so use the new preview instead.

### P078.17  Photograph guns and helmets too   [SOL] [T0]
Goal:   All twenty-six shop items now have a picture.
Read:   tools/shots.ts, design/shop.json
Change: tools/shots.ts
Do:     1. Add one picture per gun colour on the default uniform. 2. Add one picture per helmet on the default uniform. 3. Name them look_guns_ and look_helmets_ followed by the id. 4. Exit with code 1 if the total is not 26.
Check:  node tools/shots.ts looks
Expect: 26 look pictures written and exit code 0
If stuck: Gun and helmet ids repeat uniform ids, so the list name must be in the file name.

### P078.18  Make one sheet of all looks   [SOL] [T5]
Goal:   A single picture shows all 26 items side by side with their ids.
Read:   tools/shots.ts
Change: tools/shots.ts
Do:     1. After the 26 pictures, draw them onto one sheet in three rows by category. 2. Write the id under each picture. 3. Save the sheet as look_sheet in the same folder. 4. Keep the single pictures as they are.
Check:  LOOK: run node tools/shots.ts looks and open out/fig/look_sheet.png: three rows with an id under each of 26 pictures.
Expect: one sheet with 26 labelled pictures
If stuck: Twelve uniforms in one row need a wide sheet or two lines.

### P078.19  Look for pale looks lost on snow   [SOL] [T5]
Goal:   Every uniform and gun stands out clearly against the snow.
Read:   src/render/draw.ts, tools/shots.ts
Change: src/render/draw.ts
Do:     1. Run the looks tool and open the sheet. 2. If a pale uniform blends into the snow, give the body a dark outline. 3. If a dark uniform hides the helmet, lighten only the helmet edge. 4. Run the tool again.
Check:  LOOK: run node tools/shots.ts looks and open out/fig/look_sheet.png; all 26 items have a clear edge against the snow.
Expect: every soldier outline is visible, including the white ones
If stuck: Change outlines only, never the colours listed in the shop table.

### P078.20  Check the patch and helmets close up   [SOL] [T5]
Goal:   The patch is upright and each helmet can be told from the others.
Read:   src/render/draw.ts, src/render/look.ts
Change: src/render/draw.ts, src/render/look.ts
Do:     1. Open the patch uniform picture and the six helmet pictures. 2. Confirm saffron is on top and the patch sits on the left shoulder. 3. Confirm no two helmets look alike. 4. Fix only size or placement if something fails.
Check:  LOOK: run node tools/shots.ts looks, open look_sheet.png: patch bands saffron, white, green from top; six helmets all differ.
Expect: an upright patch and six different helmets
If stuck: The preview faces up, so the left shoulder is on the left side of the picture.

### P078.21  Check every item id has a drawing   [SOL] [T1]
Goal:   A new shop row without a drawing fails a test.
Read:   design/shop.json, src/render/look.ts
Change: src/render/look.ts, test/app/look.test.ts
Do:     1. Write the test "look: every shop id resolves". 2. Loop over all uniforms, guns and helmets in the table. 3. Check each gives its own look and does not fall back by mistake. 4. Check the counts are 12, 8 and 6.
Check:  npm run test:one -- "look: every shop id"
Expect: 1 pass, 0 fail
If stuck: The jungle, steel and standard items are meant to equal the default.

### P078.22  Keep story pictures unchanged   [SOL] [T1]
Goal:   Story pictures and the casualty still look exactly as before.
Read:   src/render/stills.ts, src/render/draw.ts
Change: test/app/look.test.ts, src/render/draw.ts
Do:     1. Write the test "look: stills use the default look". 2. Draw every still on the fake canvas. 3. Check no chosen uniform colour can reach the stills, since they take no look. 4. Check the soldier colours match the default.
Check:  npm run test:one -- "look: stills use the"
Expect: 1 pass, 0 fail
If stuck: The stills call drawSoldier with no look, so a failing test means a default changed.

### P078.23  Make sure looks never change the rules   [SOL] [T1]
Goal:   Choosing a look has no effect on strength, speed or results.
Read:   src/render/look.ts, src/render/draw.ts, docs/IZZAT.md
Change: test/app/look.test.ts
Do:     1. Write the test "look: the world is unchanged by drawing a look". 2. Create a mission, copy its data as text, then draw it with a gold look. 3. Compare the data text before and after. 4. Check that the look file imports nothing that changes the world.
Check:  npm run test:one -- "look: the world is"
Expect: 1 pass, 0 fail
If stuck: This protects rule nine: nothing bought makes the soldier stronger.

### P078.24  Write the looks guide note   [SOL] [T5]
Goal:   The architecture page says where looks live and how to add one.
Read:   docs/ARCHITECTURE.md, src/render/look.ts
Change: docs/ARCHITECTURE.md
Do:     1. Add one row under adding things for a new uniform, gun colour or helmet. 2. Say that colours need only a table row. 3. Say that a new helmet shape also needs one case in drawHelmet. 4. Name the looks picture command as the check.
Check:  LOOK: open docs/ARCHITECTURE.md; the new look row names the table, drawHelmet and node tools/shots.ts looks.
Expect: one new row in the adding things table
If stuck: Keep it to a few lines; the rest of the page stays unchanged.

### P078.25  Phase gate: prove phase 78 is done   [SOL] [T2]
Goal:   Every success line of the spec points at code or a test, and the phase is marked Converged.
Read:   specs/P078/spec.md, specs/P078/tasks.md
Change: specs/P078/tasks.md
Do:     1. Walk the success list of the spec and point at the code or test for each line. 2. Append any missing work as new lines at the end of the tasks file. 3. Mark the phase Converged with today's date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; add new ones after the last.

## Verification

- P078.01–.09, .15–.21 and .24 map the 12 uniforms, 8 rifle finishes and 6 helmets into the tactical previews. All 26 PNGs and the full contact sheet matched the inspected set byte for byte. Each group had distinct renders. The two pale contours measured 5.15 to 1 against snow.
- P078.10–.12 check the left shoulder position, upright stripe order and all four role bands. The enlarged patch had saffron, white and green centers at y 101, 107 and 113.5. The 3D variant uses three embroidered sleeve tabs. V007.09 and .12 check facing, order, surface exposure and skin budgets.
- P078.13–.14 select a full look at mission start for both cameras. V007.01–.08 add physical helmet covers and rifle finishes on the player and saathi. V007.10–.11 keep the 3D title and Chowki in the worn kit.
- P078.22–.23 verify fixed story art and an unchanged mission state. The new field appearance is render-only. The store and purchase controls are in P080.
