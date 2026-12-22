# The ₹15,000 Android baseline

**Physical proof and player feedback are pending.** A desktop, emulator, headless run, simulation or encoded clip cannot establish phone performance.

## What to keep

Keep the mountain terrain grounded and beautiful, threats readable and controls responsive. Preserve decisions about cover, ammunition and movement. Load one map at a time and count rounds in data. Avoid allocating an object per stored round.

Trim rendered debris, effects, shadows and distant detail first. Reduce how much happens at once. If the phone still struggles, shorten the game or cut maps, ammunition types or encounters. Record the measured bottleneck, the design tradeoff and the result of retesting.

## Where to test

Use a physical Android phone. Save dated Indian retail evidence showing **₹15,000 or less** for that exact model, RAM and storage variant, including tax and without an exchange or bank offer. Record the price, source, phone variant, Android version, build ID, runtime, graphics settings and test route.

Test the first integrated Sherdil 2 firefight. Before S022 signoff, repeat on the current build in the heaviest full 3D scene. Document why its opponents, terrain and effects represent peak load. One run can cover both only if the first fight is still the heaviest and the build is identical. Retest later milestones on their updated builds.

## How to judge a run

Play for **60 uninterrupted minutes** with normal 3D settings and active combat. Repeat the route as needed. Keep timestamped traces and the review with the build. Missing evidence leaves the result pending.

- **Frames.** Target 30 FPS. Each of 60 consecutive one-minute windows must show at least 1,800 newly presented game frames. Exclude duplicate display refreshes and simulation ticks. Report p95, p99 and maximum frame gaps in milliseconds. Mark gaps over 100 ms on the timeline. Review clusters, sustained slowdowns and the worst moments. Disruptive stalls fail even if the average passes.
- **Heat and memory.** Track thermal status, throttling and process memory over time. Review peaks, growth and late-session slowdown. Reject overheating, persistent memory growth, crashes, graphics context loss or renderer fallback.
- **Controls.** Measure real touch-to-visible response in milliseconds early and late under load. Try movement, aiming and reloading together. Record missed or stuck inputs. Reject unreliable or sluggish controls.

Separately test backgrounding and resuming, then closing and restarting. Confirm playable 3D, working touch and the expected game state after each.

Judge engagement separately with human players. Record which choices mattered, where attention dropped and whether they wanted another run.

## Frame trace check

Capture actual presentation timestamps on the physical phone, for example from the Android compositor's FrameTimeline for the game surface. Count each new game frame once and exclude duplicate refreshes, display vsync events and simulation ticks. Keep the original trace with the device, price, build and route records. Set the start and end from the capture clock so leading and trailing gaps remain measurable. Export a single continuous hour of active play without pausing, backgrounding or cutting out intervals.

Export JSON with `durationUs` equal to `3600000000` and `presentedUs` an array of strictly increasing integer microsecond timestamps relative to the capture start, from zero up to but excluding `durationUs`. Run `node tools/phone-frames.ts trace.json`. The JSON report lists counts for all 60 minutes, first and last ten-minute FPS, and nearest-rank p95 and p99 and maximum gaps, including positive gaps at both capture boundaries. The stall timeline includes every gap over 100 ms.

Exit status `0` means every minute met the timing floor and no stalls needed review. Status `1` means at least one minute missed the floor or a stall needs manual review. Status `2` means the file is missing or invalid. A trace cut short within a claimed hour fails on deficient minutes or needs review for its trailing stall when that gap exceeds 100 ms. The checker screens supplied timing only. Keep the physical device and price evidence, heat and memory results, touch measurements and player feedback separately.
