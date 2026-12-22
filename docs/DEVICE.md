# Device performance checks

Use `?dev=1&perf=1` on the game URL to enable the timing panel during play. A three-finger tap toggles it in a developer session. For a repeatable crowd comparison, select **200-enemy scene** in the panel or open `?dev=1&fresh=1&stress=1`. The crowd uses the Mission 6 bridge and replenishes its population during the run.

The panel counts simulation ticks per second and rendered frames per second. **Step** and **Draw CPU** show the average and 95th percentile in milliseconds across the latest 120 samples. **Draw CPU** measures the game’s drawing and WebGL submission work. The frame rate shows how often the game produces a frame.

## 15-minute battery and heat check

1. Record the phone model, operating system, RAM, game build, and rendering view. Start with at least **80% battery**, unplug the phone, set brightness to **50%**, and leave game sound on. Keep the phone unplugged for the entire run.
2. Enable the timing panel and start a campaign mission. Start the timer as play begins. Keep playing campaign missions for 15 minutes and start the next one promptly after a result. Use the same view throughout the run.
3. Record battery percentage, temperature in °C, and the FPS shown during active play at minutes **0, 5, 10, and 15**. Use the same temperature source for all four readings and record which source you used. Capture the timing panel with each reading so the next run can be compared against it.

| Minute | Battery (%) | Temperature (°C) | FPS | Mission and view |
| ---: | ---: | ---: | ---: | --- |
| 0 | | | | |
| 5 | | | | |
| 10 | | | | |
| 15 | | | | |
