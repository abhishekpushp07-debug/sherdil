# Sherdil quality rubric

The target is **90/100 or higher on each of the 80 parameters**. Score the integrated build against the current release scope. Record the commit, artifact, test dates, device and graphics mode, language, cases, evidence links, reviewers where applicable, and score for each parameter. Mark a parameter **Unscored** when required evidence is missing. Keep emulator, browser, and physical-device receipts identified. [Valley specification](./history/pre-codebook/005-valley/spec.md) · [Izzat rules](./IZZAT.md)

## Scoring

- **V · Verification.** Before testing, list the cases for the row. Give 90 when every required case passes. If a case fails, use the whole-number percentage of passing cases, capped at 89. Give 95 when the same build also passes predeclared boundary or stress cases. Give 100 when an independent tester repeats the full set on a fresh installation with the same results and every issue affecting the row is closed.
- **H · Human review.** Use five independent reviewers who see the same unedited gameplay or capture set and the row’s reference criteria. Include relevant domain reviewers for terrain, animation, language, audio, or accessibility. Each reviewer records a score and timestamps or screenshots. Use the second-lowest score, so reaching 90 requires four reviewers at 90 or above. Anchor scores at 0 for absent, 50 for a recognizable result with recurring problems, 75 for a convincing result in some cases, 89 for a localized problem that breaks the stated criterion, 90 for meeting the criterion throughout, 95 for sustained polish in difficult cases, and 100 for exceptional quality across an independently repeated sample.
- **V+H.** Apply both methods and record the lower score. For release checks, include the smallest supported phone layout, the lowest supported physical handset, a representative second handset, the tactical fallback where applicable, and all three languages for locale-dependent rows. Use continuous play captures for behavior and stills for frame inspection.

## Valley and 3D world

| ID | Parameter | Method | Evidence required for 90 |
|---|---|---|---|
| Q01 | Kashmir landscape character | H | Compare the fictional valley across three viewpoints with a curated regional reference set. Region-informed reviewers recognize the region’s characteristic valley form, ridgelines, vegetation, and snow patterns. |
| Q02 | Three-dimensional mountain relief | V+H | Record lateral and forward camera motion near and far from peaks. Ridge bands separate naturally with depth, and the mountain volume remains convincing through turns. |
| Q03 | Geological form | H | Review near slopes and distant faces across altitude bands. Rock strata, erosion, scree, and transitions into soil read coherently at their respective scales. |
| Q04 | Snow and ice | V+H | Inspect lit and shaded snow, exposed earth, and playable ice under movement. Accumulation follows surfaces and terrain, and ice remains identifiable at play distance. |
| Q05 | Vegetation | H | Inspect near forest, sparse high slopes, and distant clusters. Species silhouettes, scale, density, and placement agree with the regional reference and leave the route legible. |
| Q06 | Ground surface detail | V+H | Inspect a moving run over soil, stone, and snow. Materials retain scale and texture across camera distances, with stable detail and believable transitions. |
| Q07 | Scene depth and atmosphere | H | Review clear, night, and storm sequences. Haze, color, scale, and silhouettes give near, middle, and far layers consistent depth. |
| Q08 | Lighting and shadows | V+H | Follow the player past varied cover in bright and low light. Actors and props share plausible light direction, contact shadows, and exposure. |
| Q09 | Weather presentation | V+H | Compare mission modifiers to live captures. Wind, snow, visibility, and night effects feel grounded and preserve the visibility rules and critical cues. |
| Q10 | Physical scenery alignment | V | Sample every cover and obstacle family along playable routes. Visible margins agree with simulation collision and walkability at each approached edge. |

## Characters and equipment

| ID | Parameter | Method | Evidence required for 90 |
|---|---|---|---|
| Q11 | Human proportions | V+H | Compare front, profile, and rear views with adult anatomy references. Segment ratios, hands, feet, head size, and stance are believable across the playable cast. |
| Q12 | Joint anatomy | V+H | Inspect extremes of major poses. Knees, elbows, wrists, neck, and shoulders bend in plausible directions and preserve believable body volume. |
| Q13 | Face and head | H | Review the establishing shot and near-gameplay views. Facial features, eyes, gaze, and head shape remain coherent at all intended distances. |
| Q14 | Clothing and material layering | H | Inspect front and back under different light. Fabric, shell surfaces, and worn edges suit the mountain environment and read at intended scale. |
| Q15 | Gear fit | V+H | Inspect helmet, gloves, boots, straps, and packs in idle and maximum bends. Gear sits against the body and stays attached through the motion. |
| Q16 | Carried equipment alignment | V+H | Review the carried weapon from both sides through idle, movement, and turn poses. Hands stay aligned to the grips and the equipment stays clear of body geometry. |
| Q17 | Rig deformation | V+H | Step through direction changes and full limb ranges. Joint skins and clothing preserve shape with stable geometry through each pose. |
| Q18 | Ally and opponent readability | V+H | In day, night, and weather captures, reviewers classify allies and opponents at play distance from silhouette and motion with at least 90% correct responses, consistent with Izzat. |
| Q19 | Encounter actor identities | V+H | Show every tracked enemy type including fixed targets, drones, and the commander. Reviewers match each to its silhouette or signature motion with at least 90% correct responses. |
| Q20 | Designed objects and scale | V+H | Compare the soldier to posts, truck, fortifications, and pickups in motion. Relative scale remains coherent, and players recognize each interactable without reading its label. |

## Animation and emotional presentation

| ID | Parameter | Method | Evidence required for 90 |
|---|---|---|---|
| Q21 | Idle performance | H | Review a held shot, an idle loop, and interrupted idling. Breathing, posture shifts, and gaze convey presence with subtle variations and clean loop seams. |
| Q22 | Walk and run cycles | V+H | Compare controlled travel at representative speeds. Stride, hip rotation, opposing arms, and weight convey human movement and match travel speed. |
| Q23 | Foot plants and terrain contact | V+H | Review stops, slopes, and turns frame by frame. Stance feet hold their contact points and lift to clear terrain. |
| Q24 | Starts, turns, and stops | H | Capture rapid reversals, diagonal inputs, and repeated stops. Weight shifts lead direction changes, and animation follows control input promptly. |
| Q25 | Action timing | V+H | Compare visible actions and effects with simulation event times. Firing, impacts, and recovery read as connected actions across weapon and actor families. |
| Q26 | Contextual mission actions | V+H | Play delivery and each rescue leg. The on-screen performance distinguishes arrival, work in progress, lifting, carrying, and return as the simulation advances. |
| Q27 | Crowd motion | V+H | Capture sparse and dense fights. Motion stays legible, transitions follow each actor, and visible actors retain identity through spawn and removal. |
| Q28 | Expressive performance | H | Review the launch portrait and representative story and gameplay moments. Body language and framing communicate resolve, vulnerability, and relief with restraint. |
| Q29 | Camera movement | V+H | Follow startup, reversals, slopes, close obstacles, and pause. The camera tracks reliably, preserves orientation, and communicates the intended focus without inducing discomfort in review. |
| Q30 | Dramatic composition | H | Review tribute, title, and interludes at phone scale. Staging gives each moment an emotional focus and room for text, then releases the player back to play cleanly. |

## Live gameplay

| ID | Parameter | Method | Evidence required for 90 |
|---|---|---|---|
| Q31 | Touch movement | V | Test drags from center to edges, diagonal input, interrupted gestures, and rapid release. Direction follows the control, and release or cancellation clears movement before the next active tick. |
| Q32 | Input across overlays | V | Play through pause, choices, retry, and focus changes with held controls. Each action fires once and each return resumes with the intended input state. |
| Q33 | Automatic combat readability | V+H | Test all equipped weapon patterns in live encounters. Players can identify the selected target, action cadence, and impact from consistent audiovisual feedback. |
| Q34 | Threat and damage feedback | V+H | Exercise incoming ranged, melee, weather, and explosive hazards. Warnings are readable at phone scale, and damage feedback identifies the event. |
| Q35 | Active objective guidance | V | Verify delivery, rescue and return, hold, summit, and designated targets in both views. Cues point to the current valid objective and clear when it becomes visible or complete. |
| Q36 | Objective progress | V | Compare display and simulation at all objective transitions, timer and grace boundaries, and the Endless clock. Counts and state agree during play and pause. |
| Q37 | Combat scene legibility | V+H | Inspect dense fights in different weather. Players can find themselves, identify an immediate threat or objective, and distinguish passable space while moving. |
| Q38 | Encounter variety and pacing | H | Play representative missions from both chapters and a long Endless run. Objective structure, terrain, threat mix, and recovery intervals sustain interest across sessions. |
| Q39 | Challenge and fairness | V+H | Replay representative early, late, and Endless encounters. Failures have identifiable causes and intended counterplay, with score and rewards matching the published game rules. |
| Q40 | Learning and recovery | V+H | Observe first-time players using the guide, failing, and retrying. At least four of five complete the first mission flow and explain their next action without coaching. |

## Progression and accessibility

| ID | Parameter | Method | Evidence required for 90 |
|---|---|---|---|
| Q41 | Campaign progression | V | Exercise a fresh profile, replay, first clears, and chapter milestones. Mission and mode access follows the established prerequisite rules in every entry path. |
| Q42 | Stars and results | V | Compare result screens with simulation for equal and fractional thresholds, loss, retry, and Endless. Each earned condition and displayed award matches the run. |
| Q43 | Equipment and reward clarity | V | Cross mission, star, and simultaneous unlock thresholds. New equipment is announced once per genuine unlock, and the collection matches available gear. |
| Q44 | Fair economy | V | Audit reward and entitlement paths. The same play earns the same progression, and purchases or ads grant no gameplay power. |
| Q45 | Record accuracy | V | Compare fresh, migrated, and veteran profiles with the record book. Counts, bests, per-kind totals, separate Endless time, and unknown values match stored evidence. |
| Q46 | Keyboard operation | V | Complete launch, navigation, play, pause, choices, and results using a keyboard. Focus and available actions are visible and predictable. |
| Q47 | Non-color indicators | V+H | Review grayscale and color-vision simulations, then test with users. Teams, alerts, objectives, and selected controls have identifying shape, symbol, or text. |
| Q48 | Visual comfort settings | V+H | Exercise available blood and visual intensity settings in their affected scenes. Changes persist and keep objectives, hazards, and interactions readable. |
| Q49 | Audio-independent play | V+H | Play with audio off. Captions and visual cues convey critical dialogue, navigation, hazards, and objective transitions, including during dense fights. |
| Q50 | Accessible text and contrast | V+H | Measure text and control contrast at phone size across busy backgrounds. Target 4.5:1 for standard text and 3:1 for large text and meaningful control graphics, with legible focus and disabled states. |

## Language, sound, and story

| ID | Parameter | Method | Evidence required for 90 |
|---|---|---|---|
| Q51 | Localization coverage | V | Audit every reachable screen, mission cue, caption, error, and setting in Hinglish, Hindi, and English. Values and interpolation display in the selected language with no missing text. |
| Q52 | Translation quality | H | Fluent readers review all three versions in context. Meaning, tone, action instructions, register, and names are natural and consistent. |
| Q53 | Typography and layout across languages | V+H | Inspect long names, Devanagari conjuncts and vowel marks, and number-heavy screens at phone size. Glyphs shape correctly and full text stays readable and within its layout. |
| Q54 | Speech and caption alignment | V+H | Review localized spoken scenes and radio against on-screen captions. Speech is intelligible and natural, and captions match meaning, speaker, and timing. |
| Q55 | Sound effects | V+H | Sample movements, impacts, equipment, UI, and weather in play. Effects sync to events, are distinct at phone volume, and scale with action intensity. |
| Q56 | Music and mixing | V+H | Listen through tribute, quiet travel, combat, pause, and settings changes on phone speakers and headphones. Level and transitions are stable, and important speech and cues remain clear. |
| Q57 | Valley soundscape | H | Listen to indoor or sheltered edges, open terrain, and weather changes. Spatial atmosphere supports scale, isolation, and the scene’s emotional tone. |
| Q58 | Story coherence | H | Review the campaign in order. Players can explain the soldier’s motive, chapter stakes, and resolution from the game material without an external summary. |
| Q59 | Mission and narrative integration | H | Match briefings, actions, radio, and results across both chapters. Objectives and consequences support the story, and transitions preserve its continuity. |
| Q60 | Izzat and tribute | V+H | Audit gameplay, story, art, text, audio, and release materials against each Izzat rule. Confirm the tribute appears first on every cold launch and that its presentation is respectful in each language. |

## Phone experience and performance

| ID | Parameter | Method | Evidence required for 90 |
|---|---|---|---|
| Q61 | Small-screen information layout | V+H | Inspect 360×640 and supported tall or inset layouts during play, pause, results, and records. Critical UI stays visible and readable at natural phone viewing size. |
| Q62 | Touch target usability | V+H | Measure primary controls at a minimum 44×44 CSS pixels on supported phone layouts. Test adjacent targets, handedness, and safe areas with actual touch. |
| Q63 | Navigation discoverability | V+H | Observe players finding settings, language, mission records, the tactical view, and return paths. At least four of five complete each task without coaching or entering gameplay by accident. |
| Q64 | HUD under live input and dense play | V | Record edge drags, captions, active powers, a full loadout, and offscreen cues together. Active controls respond and reserved HUD regions remain free of overlaps. |
| Q65 | Viewport and lifecycle fit | V | Check supported orientation handling, browser chrome shifts, safe insets, and app return. Canvas mapping and touch hit areas remain aligned after each change. |
| Q66 | Frame pacing | V | Capture representative traversal and dense combat on the minimum supported 3D handset. The 95th-percentile frame time is at most 33.3 ms in each measured sequence. |
| Q67 | Input responsiveness | V | Use high-frame-rate capture on a physical handset for at least 30 taps or drags across menu and combat. Visible response arrives within 100 ms at the 95th percentile. |
| Q68 | Cold load to interaction | V | From five cold offline launches on the minimum handset, record tribute appearance and first available interaction. Tribute is first and interaction is ready within five seconds on every launch. |
| Q69 | Resource lifetime | V | Profile ten mission, pause, retry, and renderer-switch cycles. After steady state, renderer objects and listeners return to the documented idle budget and memory shows no sustained growth. |
| Q70 | Sustained play | V | Profile a 20-minute session on both physical handsets. The final five minutes retain playable frame pacing and effective input, with a recorded thermal and battery trace. |

## Reliability and delivery

| ID | Parameter | Method | Evidence required for 90 |
|---|---|---|---|
| Q71 | Deterministic simulation | V | Replay the golden inputs against the release revision and compare expected outcomes. Confirm equivalent results with the tactical and valley views. |
| Q72 | Render isolation | V | Draw the same world repeatedly in both modes during play and overlays. Core state, RNG, input, and save storage stay identical without an authorized transition. |
| Q73 | Graphics recovery | V | Force lost context and unavailable graphics during launch and play. The tactical view stays available, state and controls remain usable, and later recovery follows the supported flow. |
| Q74 | Pause and interruption recovery | V | Lock, background, blur, resize, and resume during active play, pause, and choices. State advances only during authorized play, and callbacks and inputs resume once. |
| Q75 | Save persistence and migration | V | Run real restart and upgrade tests with fresh, legacy, current, and newer-version saves. Supported progress survives and each version follows its documented handling. |
| Q76 | Save failure recovery | V | Exercise malformed main and backup values and failed writes. Recovery selects the correct fallback, reports the outcome once, and preserves recoverable progress. |
| Q77 | Complete offline play | V | Start a clean release build with networking blocked. Play a mission to results and reopen the saved profile using only packaged assets and code. |
| Q78 | Complete playthrough stability | V | Complete both chapters and representative Endless sessions, including a victory, a loss, a retry, and a restart. Review logs for crashes, uncaught errors, hangs, and progression blockers. |
| Q79 | Package and asset provenance | V | Build the standalone artifact from a clean checkout and verify pinned runtime components, asset rights and notices, and matching release contents. |
| Q80 | Release handoff | V | Independently install or open the versioned artifact through its intended distribution path. Verify play, saved progress, fallback, and user instructions against the recorded artifact ID. |
