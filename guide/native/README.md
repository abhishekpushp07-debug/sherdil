# Sherdil · native Android field guide

**Make the first night worth playing twice.** A soldier arrives at Chowki 7 above a fictional Kashmir-inspired valley. There is barely time to reach the armoury before the ridge lights up. Spend those seconds gathering rounds or preparing the post. The route, the cover you reach and the moment you stop firing all change what happens next.

God’s plan is a reminder to work patiently, take responsibility for the details and be honest about what players actually feel. Use PUBG as a benchmark for immediacy, believable movement and readable danger. Give Sherdil its own places, soldiers, interface, sound and story. Cut scope before sacrificing response or the beauty of the mountains.

[Illustrated guide · 913 pages](Sherdil-Native.pdf) · [Claude prompt](CLAUDE_HANDOFF.md) · [Codex assignments](CODEX.md) · [Claude assignments](CLAUDE.md) · [Integration contract](CONTRACT.md) · [Evidence format](QUEUE.md)

## Who builds what

| Responsibility | Codex | Claude |
|---|---|---|
| Whole phases | 75, including 25 through N050 | 75, including 25 through N050 |
| Implementation pockets | 2,250 | 2,250 |
| First independent change | [N001.01 · Android project](phases/N001.md) | [N002.01 · Kotlin world types](phases/N002.md) |
| Initial 3D responsibilities | Android host, Filament, terrain, lighting, camera, controls and integration | Rules, human rig, animation, weapon contact, perception and enemy behaviour |
| Branch | `codex/sherdil-native` | `claude/sherdil-native` |

[owners.csv](owners.csv) assigns all 150 phases, prerequisites and primary paths. The split is by whole phase and pocket count. Time per phase will vary. Both teams build one offline, single-player Android game. Use Kotlin for application and gameplay, Filament for 3D and a standalone Kotlin/JVM module for deterministic rules. No embedded browser, JavaScript runtime or online dependency during play.

Codex owns root Gradle files under `native/`, the Android app and host bindings. Claude can start `native/rules/` immediately using its own pinned wrapper. Codex supplies the test tools at N003, then connects the builds. For N034 Claude owns checkpoint encoding and the dedicated adapter. Codex owns Android lifecycle recovery at N035. A phase owner can add tests for that work. Ask for a shared interface change through a small contract proposal and a failing example on the branch. The other team retains its files.

## Start or resume one pocket

From separate checkouts, inspect local edits, the last accepted record and the latest shared branch before working. Do not duplicate a running change. From the repository root use Python 3.10 or newer.

```sh
git status --short --branch
git fetch origin sherdil-2
git log --left-right --oneline HEAD...origin/sherdil-2
python3 -B guide/native/queue.py --all
python3 -B guide/native/develop.py
```

1. Choose the earliest feasible implementation assigned to your team. Move to another independent pocket or phase when blocked. Use the separate [development and review queues](QUEUE.md). Open its `phases/Nxxx.md` section and just the relevant contract, source table or design reference. [pockets.csv](pockets.csv) contains the machine-readable queue. Keep the phase text and CSV in sync.
2. Check that the stated proof can fail with the feature missing, broken or too late. Repair weak or contradictory checks before coding. Log the ID, reason and revised check in the change. Flag any phase with more than five repairs for wider review. Never tune a design number to hide a failure.
3. Work in a small, reversible change. For TEST, first demonstrate the failing case and then rerun it with a counterexample. RUN exercises an integrated path. SEE, WATCH and HEAR require inspection of the actual output. DEVICE and PLAY require the specified hardware or people. After three failed attempts keep the failure, cause and next step outside the accepted ledger. Continue independent work.
4. Review the result against its named check. Record a passing change once in `guide/native/ledger/<owner>/<id>.md` following [QUEUE.md](QUEUE.md). Cite the actual build, observed result and independent review evidence. Keep unaccepted work and personal responses private. The queue validates structure and prerequisites. People verify the proof.
5. Commit by pocket ID and publish the reviewed change to the assigned branch. Handoff includes commit, paths, affected contract, real check output and risks. Codex verifies the combined candidate before incorporating changes into `sherdil-2`. Bring accepted prerequisites back to each topic branch without rewriting history. No direct changes to main or the legacy branches. No automatic merges.
6. Pocket 30 reviews the previous 29 records and reruns affected checks on their combined build. Advance only on a passing gate. Test the queue itself with `python3 -B guide/native/test_queue.py` when its logic changes.

MAX marks work needing the strongest review. STD marks routine work. Use the requested Astra 6.3 Ultra and Sol 6.2 preferences for Codex where selectable. Claude uses its own available tools. Never report a model or review that was unavailable.

## The first playable mission

| Phases | What must be convincing |
|---|---|
| N001–N005 | Installable offline Android build, pure simulation, measurable 3D asset imports and an early physical phone trial. |
| N006–N017 | Choose when to move, peek, collect, reload and hold fire. Share one terrain surface between collision, visibility and feet. Preserve a recognisable skyline at dusk. |
| N018–N027 | A soldier shifts weight, braces, plants a boot and reaches the magazine. Enemies rely on sight, sound, memory and communication. Inspect isolated rigs and scenes with labelled fixtures until integration. |
| N028–N038 | Replace fixtures with the real field. Check shoulder rotation, sight zoom, tap-to-turn alerts, sound, saves and touch together. Use landscape on a regular phone, “phone teda karo” in portrait and the full near-square display on an open Fold. |
| N039–N046 | Play both routes, explain deaths, allow a quick retry and replay the decisive events. A choice to save ammunition must be visible later in the fight. |
| N047–N050 | Verify the hardest scene on a real budget phone. Observe independent players. Review the exact APK with the owner before expansion. |
| N051–N150 | After approval, expand the story, equipment, operations and solo Akela Sher mode. N115 brings the accepted mission into campaign continuity. Only new campaign behaviour earns credit. |

**Chowki 7.** Start on a 160 × 220 m hillside with 20 rounds loaded and 40 in reserve. The post has three entrances, 30 cover pieces, 26 pickups and 15 opponents. Finish two placements or let the 60-second deadline begin the encounter. Trigger the 20-second flare once. Late placements remain possible. The western group revealed by the light must still have its real position, injuries and ammunition when it moves. Advance the three probes at 0, 70 and 140 seconds. Resolve collapse before success at 210 seconds. Recover the scout's radio and hold the rooftop signal for three seconds. [Mission](phases/N039.md) · [Flare and flank](phases/N042.md) · [Replay](phases/N046.md)

## What counts as proof

- [Phone checks](../../docs/v2/PHONE.md) apply throughout. Use a documented Indian retail variant at ₹15,000 or less. Measure 60 uninterrupted minutes of active play with at least 1,800 newly presented frames in **every** minute. Review stalls, heat, memory and actual touch response. Reject crashes and renderer fallback. Keep the trace for the [timing check](../../tools/phone-frames.ts). Repeat on the final signed candidate. Trim effects, distant detail, simultaneous work or map count before compromising clarity and response.
- [N050](phases/N050.md) carries forward the S022 review. After three attempts collect the [12 answers](../../docs/v2/SLICE_FORM.md), corrections, physical evidence and at least 60 independently supported criteria. N050.23 requires the owner's actual **haan** on that build. Missing, stale or negative decisions leave expansion closed. N051 onward requires N050.30.
- [35 reserved checks](owner-checks.csv) are assigned to a team for preparation and evidence collection. Only the indicated person can play, judge, authorise or give professional advice. Never collect signing credentials or personal identifiers. Keep [Izzat](../../docs/v2/IZZAT2.md) in the art, story and interactions.
- [360 criteria](criteria.csv) link the 90 original factors to native pockets. The original 288 milestone rises to **324 of 360**, with at least **36 of 40 per category** for the full candidate. [80 experience measures](quality.csv) each require **90/100** under the [review rubric](../../docs/QUALITY.md). Apply native equivalents for earlier platform terms. A missing measurement remains unscored. No average can mask a weak category.

## How the edition was built

| Material | Use |
|---|---|
| [K01–K20](planning.csv) | 20 groups × 25 decisions = 500 planning pockets. Their proposed checks guide implementation. They earn zero build credit. |
| [Original guide](../Sherdil%202%20-%20Guide%20-%20100%20Phase%202500%20Pocket.pdf) and [source map](source-map.csv) | All 2,500 original pockets have a source page and a native destination. In each adapted phase, .01–.24 carry the design forward and .30 replaces the old .25 review. |
| Challenges and native phases | Five additional checks in each adapted phase add 500. Fifty additional phases × 30 add 1,500. Together the native plan contains 150 × 30 = **4,500** implementation pockets. |
| [Expedition design](../../docs/expedition/README.md) and legacy code | Retain the 125 early design decisions and the historical web checkpoint at `fb23b099` (S006.24, 149 of the first 550). Use those only for design and reference fixtures. |

The plans and their links establish coverage. At publication the native ledger starts at **0 of 4,500**. Consult the live queue for current progress.
