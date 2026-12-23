# N018 design, fixed by the coordinator

Read first: `guide/native/fleet/README.md`, `guide/native/phases/N018.md`, `docs/v2/IZZAT2.md`, `guide/native/CONTRACT.md`, `docs/v2/PHONE.md`.
Package `app.sherdil.actors.rig`, under `native/actors/src/{main,test,tools}/kotlin/app/sherdil/actors/rig`. Pure Kotlin on the JVM, `main` never touches java.awt, a clock or a file.
M09 (walk) and M10 (hold) are already running and wait for our skeleton, pose and renderer, so publish those first.

## Axes
Metres. Model space is Filament's: +X is the man's right, +Y up, -Z forward, origin on the ground between the soles. World is (east, up, south).
Heading h is clockwise from north and turns forward to (sin h, 0, -cos h), so it is a rotation of -h about +Y. The asset needs no import turn.

## Skeleton
`enum class Bone(parent, rest position)`. REST is a man standing straight with his arms hanging, palms to his thighs. Every bone's local frame is parallel to model axes at rest, so a pose reads like anatomy: knee, elbow and hip flexion are turns about X. Local rotations are quaternions relative to rest, identity everywhere = rest.
The body is SCULPTED in BIND, an ordinary Pose of the same skeleton: arms about 45 degrees out, legs slightly apart, fingers a little spread, so neither sleeve and flank nor thighs merge. Inverse bind matrices come from solving BIND.
Bones: PELVIS WAIST SPINE CHEST NECK HEAD; each side CLAVICLE UPPER_ARM FOREARM HAND, three per digit for THUMB INDEX MIDDLE RING LITTLE, THIGH SHIN FOOT TOE.
Derived helper joints, never posed by an animator, computed from their neighbours when the palette is made: half-bend at elbow and knee, upper-arm twist, forearm twist, hip half-bend if the pictures need it. Linear blend skinning is all Filament gives us and these are what keep volume.
Proportions (barefoot 1.70 m plus a 30 mm sole, Drillis and Contini segment ratios): hip joint 0.93 high and 0.09 out, knee 0.515, ankle 0.10, shoulder joint 1.42 high and 0.175 to 0.185 out, upper arm 0.316, forearm 0.250, hand 0.185, boot 0.29 long, head 0.22 tall and 0.155 wide, eye 1.60 which must equal `StanceRow.STAND.eyes` within 2 cm. Helmet crown near 1.78.

## Pose
`class Pose`: pelvis offset from rest, and a quaternion per Bone. Copy, blend (shortest path), blend with a per-bone mask for upper body over legs. `Placement(feet, heading)` puts it in the world. `solve(pose, placement)` gives world transforms. Joint limits per bone as flexion/abduction/twist ranges in degrees with a clamp, elbow and knee being hinges. Two-bone IK with a pole that never stretches a limb: unreachable targets leave the arm straight and return the remaining gap. `reachHand` and `plantFoot` style helpers on Pose are what M09 and M10 call. Sockets are named frames on bones: right and left palm grip, shoulder pocket, eyes, head, back, two slings, holster, heel and toe contacts of each boot, patch.
Quaternions and vectors may be small immutable data classes for authoring. The per-frame palette goes into a caller-owned FloatArray.

## The body is an implicit surface
Do NOT use stacks of rings or raw boxes for the man; that is the toy look the owner rejects. Sculpt each garment as a signed distance field (round cones, ellipsoids, rounded boxes, smooth union, cuts, low-amplitude fold displacement that follows how cloth really bunches at elbow, knee, waist and cuff) and mesh it with surface nets. Each piece is its own closed surface and overlaps its neighbour, so no seam can open: jacket, trousers, boots with sole and tread, gloves with five separate fingers, head with a real face shape (brow, nose bridge, cheekbones, eye sockets and eyes), neck gaiter, helmet with cover, rim and chin strap, plate carrier with pouches, belt, packs 1 to 3 with straps. Fine cells for hands and face (5 to 7 mm), about 15 to 20 mm for cloth. Normals come from the field gradient.
Skin weights are ONE function of the bind position and the piece's allowed bones, at most 4 influences, normalised. Two garments that touch therefore move alike.
Near level about 15 to 18 thousand triangles for the fully equipped man, middle about 5, far about 1.2, all from the same fields with larger cells.
Vertices carry position, normal, UV in metres (dominant-axis projection, duplicate vertices on the seam), linear colour with baked occlusion, 4 joints and 4 weights. Triangles are grouped by surface: CANVAS, WEBBING, RUBBER, METAL, SKIN, GLOVE, GLASS, WOOD. Equipment lives in separate meshes on the same skeleton: vest, helmet, packs, each weapon.
Weapons are hard-surface: bevelled boxes, turned profiles and extruded outlines, real sizes, no brand marks.
Sculpting runs at build time. A tool bakes `build/actors/soldier.glb` plus a manifest of bones and sockets. The phone only loads.

## Renderer, `src/tools`
Triangle rasteriser to PNG: perspective and orthographic cameras, z-buffer, 2x2 supersampling at least, interpolated normals, GGX specular with roughness and small procedural normal detail per Surface (weave, ribs, broad rubber, leather), sun plus sky plus an optional point flare, a shadow map, ground plane or step, vertex occlusion, filmic tone curve. Labelled contact sheet: frames in a grid with time stamps. Runs on several threads; one 900 px view within about a second or two after warm-up. Public and simple for M09 and M10: `Sheet` / `view(...)` functions that take poses, kit, camera and an output file. Output goes to `native/actors/build/pictures`.

## Izzat
Olive and earth cloth, one original fictional patch (a plain mountain-and-lion-paw or mountain-and-star device with no letters, no flag, no real formation sign). Nothing national or religious on foes. No blood.

## Working rules
- Repo of record is /home/user/sherdil on `claude/sherdil-n018`; only the builder edits production files there. The breaker and the reviewer have their own checkouts at `/tmp/claude-0/s/306077540443/scratchpad/breaker` and `.../reviewer`; update with `git checkout --detach claude/sherdil-n018` after reverting your edits. Break things only in your own checkout.
- Gradle: `export LC_ALL=C.UTF-8; native/rules/gradlew -p native/actors test --tests '*NameTest'` (~/.gradle/init.d is set up). Keep the daemon warm. Checks should end within about a minute; split independent slow ones and run them side by side. Never skip a check to save time.
- Commits by pocket, `N018.07: title`, no push (the coordinator pushes). End each commit message with
  Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>
  Claude-Session: https://claude.ai/code/session_01FchHRjuCKBgczyxh7B4bvx
  and put no model name anywhere else.
- No agents of your own. No JavaScript in the game; a browser is allowed only as a test instrument.
- Look at every picture yourself with the Read tool and judge it as a strict art director: is this a believable adult man?
- Never claim a device, a person or Filament on Android was used. Report numbers you actually saw.
