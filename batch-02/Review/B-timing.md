# B051–B100 · Sentry timing and contact

All measurements describe the supplied rig and recorded effects. The 3D material changes retain the camera, joint matrices, weapon models and shot geometry. A full-size comparison and the paired family proofs provide the visual check.

## Reading the CSV

- The source frame and weapon come from queue/B.csv. The pose digest covers the complete, uncompressed scene/b.npz row. The reference, PNG and RGB hashes cover the original reference JPG file, candidate PNG file and candidate RGB bytes respectively. All use SHA-256.
- L and R are the character’s left and right. Elbow degrees estimate the rotation between the upper and lower arm axes in the supplied pose. These estimates describe posture, without measuring force or precise joint anatomy.
- Weapon pair counts refer to triangle pairs with a non-coplanar edge crossing a triangle interior. A positive count indicates mesh overlap in the recorded pose. A zero count is inconclusive. The nearest-vertex measurement gives an upper bound on minimum surface distance, subject to rounding to whole millimetres. Crossings and distances alone do not establish which surfaces are visible.
- The recorded effect data uses transparent quadrilaterals. A distinct pale quad identifies each flash core. A matching pair of brown and gold quads represents each case. The number of rows with a core includes the residual glow in the next recorded pose. Positions use the recorded 46° vertical camera, rounded to pixels at 1280 × 720 from the top left. The muzzle estimate averages the weapon vertices at the forward extremity. Each effect coordinate averages its four projected corners. Overlap with the subject and positions beyond the frame explain why only some cases are visible.
- The peak core RGB is the colour of the brightest pixel by channel sum in an 11 × 11 square around the projected core centre. The empty field indicates no core quad in that pose.
- The viewer sees stills. Visibility between poses, runtime response, device performance and gameplay remain untested.

## Reading the three recoil arcs

The individual views use slightly different cameras, so vertical motion is easiest to compare in the supplied world coordinates. The muzzle rises approximately 41 mm from B057 to B058, 33 mm from B071 to B072 and 16 mm from B086 to B087. Each pair shows the same change of recorded frame from 24 to 25. The glow remains visible in the second frame of each pair. Sixteen of the fifty images contain one recorded core. Several are residual glows from the preceding firing tick.

Heights are reported in millimetres relative to world Y = 4 m. Forward distances increase toward negative Z, starting at Z = 48 m. Use differences between poses of the same character and weapon. The head, shoulders, waist, both boots, support palm and trigger palm track groups of vertices whose first joint indices are respectively 5, 6 and 29, 0, 27 and 50, 32 and 9. These averages describe visible mass movement approximately. They do not locate joint pivots, ground contact or the centre of gravity. Where IDs step back in time, use the source frame column.
