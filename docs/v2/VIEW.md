# Nazar: the camera, and how far the player sees

A third-person camera that turns, an aim that helps, and a zoom that follows the sight on the gun. It is what lets a rifle at 45 m and a sniper rifle at 160 m both be played on a phone, and what keeps far shots fair.

1. The camera stands behind the soldier, looks the way he looks, and always shows the ground out to the horizon. Its direction is called look. Look belongs to the screen, not to the rules: the rules take movement as world directions, so a replay does not depend on the camera.
2. The stick is read relative to look: up on the stick is forward on the screen. While the camera turns by itself, the stick keeps the frame it had when the turn began, until the thumb lifts or the turn ends.
3. Look changes in three ways. A drag on the right half of the screen, outside the buttons, turns it (0.25 degrees a pixel). When the soldier takes a target outside the middle third of the screen, look eases toward him at up to 120 degrees a second (60 with reduce motion), unless a drag is under way. Tapping an edge marker targets that enemy and turns to him.
4. Automatic fire picks only targets inside the sight limit of the gun in hand: iron or red dot 80 m, 2x 140 m, 4x 220 m, 8x 320 m. The DMR has a 2x and the sniper rifle a 4x built in; the 84 mm launcher has a 2x.
5. Zoom: when the target is beyond 40 m the camera narrows its view, in 0.3 s, until he stands at least 28 px tall on a 720 px short side, up to the power of the sight: iron and red dot 1.5 times, 2x 3 times, 4x 6 times, 8x 12 times. While zoomed the soldier sits in the lower left of the screen.
6. Holding the Nazar button zooms to the full power of the sight along look with no target; the drag turns more slowly by the zoom; the soldier can only walk while it is held.
7. An enemy who has noticed the soldier or is firing at him and is off screen gets an edge marker with his kind and distance. One who is on screen but under 14 px tall gets a small ring. A tell from either shows on the marker or ring.
8. Nobody enters the map within 25 m of the soldier, or at a point he has a clear line to within 150 m, whichever way the camera looks.

| Sight | Limit (m) | Zoom (times) |
|---|---|---|
| iron | 80 | 1.5 |
| reddot | 80 | 1.5 |
| x2 | 140 | 3 |
| x4 | 220 | 6 |
| x8 | 320 | 12 |
| binoculars | 300 | 10 |

Numbers: `design2/view.json`. Code: `sightLimit` in `src/core2/aim.ts` (phase 5), fair entry in phase 17, the camera and look in phase 18 (`src/app2/look.ts`), markers in phase 19, the stick, the drag and the Nazar button in phase 20.
