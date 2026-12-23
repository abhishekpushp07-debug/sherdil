# Native development and acceptance

## Continue coding while final tests wait

The owner will test at the end. Run `python3 -B guide/native/develop.py` for the next provisional Codex task in each first-mission phase. Use `--all` to see later implementation options. Check real code dependencies, keep provisional work isolated, and move to an independent task if an interface is missing. A fixture must be identified and replaced before integrated acceptance. Keep owner decisions, physical tests and release approval for direct review.

Record one row per provisional pocket in [development.csv](development.csv). Use `checked` for a verified software check, `partial` for unfinished implementation and `waiting` for a concrete unresolved dependency. Cite a source commit, a reproducible check or observed failure and the remaining review. Revisit partial and waiting rows when inputs arrive. These rows never enter the reviewed count. Recheck the integrated build and record formal acceptance in prerequisite order only after authentic evidence is available.

## Formal acceptance queue

Run `python3 guide/native/queue.py` with Python 3.10 or later. The script reads `pockets.csv` and the optional `ledger/` directory beside itself. It writes nothing. With an empty ledger, each owner's earliest eligible start is shown. Later pockets wait for the previous pocket in their own phase. A blocked phase leaves other eligible phases available. Exit status 0 means the plan and ledger passed validation. Exit status 2 means a file or validation error made readiness unavailable.

The CSV contains N001.01 through N150.30, thirty pockets in each of 150 phases. Codex and Claude each own 75 complete phases. A phase opener can list several prerequisite .30 gates separated by spaces or leave the field empty. Every other pocket lists only its immediate predecessor.

## Record reviewed evidence

The implementer gathers the build identifier, actual check and outcome. The assigned team verifies the evidence against the pocket and adds the accepted entry at `ledger/<owner>/<id>.md`. Proposals, failed checks and unreviewed evidence belong elsewhere. For formal review, run `python3 guide/native/queue.py --all` and select only your own eligible rows. Use these five case-sensitive labels, one per line, with the actual values substituted.

- `Build:` Immutable commit or build identifier.
- `Check:` Command or physical observation and a short result or evidence reference.
- `Result:` The literal value `PASS` after verifying the result.
- `Reviewer:` The actual reviewer or checking agent. A real owner decision, device run or player trial requires its own direct evidence.
- `Review:` A separate evidence reference such as a test name, trace, capture timestamp or peer review.

A ledger entry is eligible only after all its prerequisite records are present. Keep exactly one entry under the assigned owner. The queue checks record form and dependencies. It cannot authenticate authorship, inspect the cited review, perform a physical device check, or grant owner approval. Verify those facts from the underlying records. A script cannot supply them.

Run the queue tests with `python3 -B guide/native/test_queue.py`.

## Decisions and evidence

For N050.23 add two lines, `Decision:` and `OwnerEvidence:`. The first requires the owner's actual **haan**. The second cites the dated decision for this exact APK. Keep a missing, outdated or negative verdict in the review log and leave this pocket open. Repeat the review after changes. The gate checks field presence and the affirmative value only. Codex must check provenance and build identity before integration. No response can be inferred from time elapsed. All records in **owner-checks.csv** also need the actual owner or indicated professional. Never put personal identifiers or private responses into the repo.

For a failed pocket, retain the test and a short recovery note outside the accepted ledger. Run `python3 guide/native/queue.py --all` to find eligible work in a different independent phase. Use the shared base for submitted dependencies and the current topic branch for that owner's own in-progress phase. A pass on a fixture never substitutes for a physical trial. Review the phase on its merged candidate after the final relevant edit.
