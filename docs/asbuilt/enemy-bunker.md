# Bunker Wala

## Numbers

Health 800, speed 0, radius 30 px and zero contact damage match `bunker: numbers match design`. Placed health uses mission scaling in `bunker: health table`.

## Brain

Range and the forward arc gate fire. Incoming damage falls to one tenth inside the arc. The bunker stays fixed and blocks movement. See `bunker: brain one`, `bunker: brain two` and `bunker: brain three`.

## Look and sound

The 2026-12-22 overhead sprite has a dark slit and a barrel pointing past the sandbag ring. The second export is identical. Both 3D cameras show the damaged bunker health marker in a staged mission 3 fixture. The authored sound map covers the bunker cues.

## Performance

The best of three 12-bunker samples measured 0.067 ms p99 and a mean of 0.013 ms. All three had zero active projectiles. These runs cover idle cost. Fire timing is checked separately.

## Differences

The 3D model retains the concrete pillbox and adds two staggered courses of hessian bags. The sprite preview scales the full barrel to fit a 200 px square. The published health export omits arrival rows for fixed structures.
