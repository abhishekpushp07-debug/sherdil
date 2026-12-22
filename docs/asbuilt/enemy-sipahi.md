# Aam Sipahi

## Numbers

Health 12, speed 62 px/s, radius 12 px and 8 contact damage match the design. See `sipahi: numbers match design` and `sipahi: health table`.

## Brain

The soldier walks toward the player, spaces contact hits by 0.6 seconds, and marches past on a bridge unless the player is within 120 px. See `sipahi: brain one`, `sipahi: brain two` and `sipahi: brain three`.

## Look and sound

The brown uniform, dark cap and short rifle match. Mission 1 shows the stock and short barrel past the body. The 2026-12-22 sprite re-export was sharp, centred and byte-identical. The 3D model holds the compact rifle with both hands. The fall maps to the kill sound. The live first encounter uses the translated foe.sipahi hint.

## Performance

The 200-actor rules benchmark after rendering finished measured a best p99 of 3.184 ms with mean 0.514 ms. Concurrent software rendering took p99 above 4 ms. See BASELINE.md.

## Differences

No campaign discrepancy. `sipahi: appears in the right missions` covers missions 1–20. Endless generates its own waves and also uses this enemy. The effects and sound rows describe authored cues. A matching runtime effect for every row has yet to be verified.
