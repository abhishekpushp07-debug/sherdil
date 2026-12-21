# Phase 003 • Personal records and unlocks

Give players an offline record book and show exactly what changed when they finish a run. Use the existing v1 profile, mission data, loadoutFor and star calculations. No new storage key, reward schedule or change to player power.

## Acceptance

- Open records from the base and return with touch or keyboard. No automatic gameplay, background animation or save writes while browsing.
- Show lifetime attempts, wins, campaign stars, play time, per-kind statistics, earned equipment and separate Endless performance. An unknown time is distinct from zero. Legacy players retain their existing stars without invented run statistics.
- Explain new equipment and mode unlocks exactly once per real threshold crossing in the results. Replaying a completed mission must not present old equipment as new.
- Display the existing star conditions with success or failure using unrounded simulation values. Ensure losses and Endless do not display earned campaign stars.
- Check long localized names, large saves, empty profiles, an actual victory and a retry. Use simulated browser evidence and mark physical checks separately.

Keep the entry script focused on screen transitions. Derive data under src/app and draw under src/render. Use existing language keys wherever possible and keep design/data.json in sync. No third-party services or changes to the books.
