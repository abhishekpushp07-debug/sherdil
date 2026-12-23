# Sherdil · Pehli Raat · Visual batch 02

This is the second set of **200 new art assignments**. Work inside this folder. Do not combine the two batches’ input or output directories.

1. Open [the gallery](GALLERY.html), [continuity sheet](anchors/LOOK.jpg) and [art direction](ART_DIRECTION.md). The [full handoff prompt](START_PROMPT.txt) lists the order and destination. Keep the earlier finished work alongside for visual comparison.
2. Give one queue to each worker. One lead handles A and checks consistency across all four. If the session offers fewer workers, preserve these lanes and work through them in small sets. Start with A054, B071, C086 and D052.
3. Make one refined 1280 × 720 RGB PNG per ID. Match the camera and the source pose and improve the feature described. Each five-image group should read as the same material and place. Review before counting the result.
4. Fill the corresponding row in `return/<lane>/notes.csv`. Use `3D` for a new scene render or `concept` for a reference-guided image. State one real change and the remaining limitations. Keep each worker in its own output directory.
5. Save the delivery ZIPs and review CSV to [the private batch 02 folder](https://github.com/abhishekpushp07-debug/sherdil/tree/sherdil-visuals/batch-02). The [first delivery](https://github.com/abhishekpushp07-debug/sherdil/tree/sherdil-visuals/batch-01) remains separate. Verify remote paths or return downloadable files if access is unavailable.

| Queue | New IDs | Focus |
|---|---|---|
| [A](queue/A.md) | A051–A100 | Six weapons, changing grips, magazine and bolt motion |
| [B](queue/B.md) | B051–B100 | Three sentry drills, anticipation, firing and recovery |
| [C](queue/C.md) | C051–C100 | Mountain light, conifers, trail transitions, weathered stone |
| [D](queue/D.md) | D051–D100 | Door joinery, stair, revetment, tank and cache |

## Local tools

Python 3.11+ can run the first check with its standard library. For the optional 3D renderer use the local dependencies in requirements.txt and an OpenGL 3.3 EGL context. The gallery and original reference JPGs work without Python. Use a separate working copy for material changes. The check protects the baseline scene.

```sh
python3 -B verify.py
python3 -B render.py A054 B071 C086 D052 --width 1280 --out work
python3 -B check_return.py --pack --label b02pilot
```

The render command reproduces the baseline. Apply your improvements before saving final images inside return/. The checker only packages completed PNGs and their notes. It rejects duplicates and obvious resized references. Review subtle changes visually. Archive sent PNGs outside return/ and keep all rows in notes.csv. Use a new label each time, for example b02A01. Each package stays below 23.5 MB. Submit reproducible settings or scene changes separately.

The numeric assignment range 201–400 refers to the second block of 200 studies. The actual output names continue the original lane numbers, such as `return/B/B071.png`. These art studies carry no software acceptance credit.
