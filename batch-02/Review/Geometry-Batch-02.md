# Batch 02 geometry audit

**All 200 camera matrices and all 100 actor records matched the original.** The two desktop vertex pipelines returned byte-identical world and clip coordinates for the shared scene geometry, actors and weapons. The sentry effect streams had identical source positions and clip coordinates.

| Compared | Coverage | Result |
|---|---:|---|
| Camera records | 200 views | Identical 16:9 matrices, 46° vertical field of view |
| Static geometry shared by both renders | 179,133 vertices per view | Matching position buffers, triangle indices and camera projections |
| Players, sentries and weapons | 1,350,210 vertex evaluations across 100 poses | Identical world XYZ and clip XYZW |
| Sentry effects | 1,616 corners across 34 views | Identical quad streams, indices and clip XYZW |

## The tree geometry changed

The revised renderer replaces 7,420 flat canopy cards with detailed firs. Each new trunk matched one original tree. The largest reconstructed base offset was 0.0210 mm and the largest tip offset was 0.0239 mm. These compare the trunk axis at the source base height and the top ring centre. Trunks extend below that base, and the new boughs change local silhouettes and occlusion. The table excludes these replacement meshes.

## How the check works

The scene archive, pose archives and camera CSVs matched byte for byte. Both hosts loaded their own assets and replayed each draw list with colour output disabled. OpenGL transform feedback on llvmpipe (LLVM 19.1.7, 256 bits) recorded the unedited vertex shaders before clipping. The check included all common static vertices, even off screen, and compared the selected common draw lists separately. It excluded scene entries with keys of 10000 or higher, which both hosts skip.

A second calculation replayed joint weights, round and magazine transforms and bolt or lid travel in double precision. Across lane A, 15 poses changed round coordinates, 19 changed magazine coordinates and 11 changed mechanism coordinates. The largest CPU-to-shader differences for actors and weapons were 0.0354 mm in space and 0.0313 pixel inside the view. Both renderers produced identical shader coordinates. The small CPU differences reflect arithmetic precision.

In the CSV, changed counts compare local part coordinates with the undeformed mesh, including hidden rounds scaled to zero. They do not count changes between renderers. Camera digests cover the uploaded float matrix. Pose digests cover the uncompressed record. Feedback digests cover the common static results, then actor, weapon and effect results where present. All digests use SHA-256.

This audit checks geometry and camera preservation. It does not test final pixels, inherited grip intersections, actual device performance or continuous gameplay.
