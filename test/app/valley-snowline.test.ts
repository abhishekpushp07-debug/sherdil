import assert from 'node:assert/strict';
import test from 'node:test';
import { relief, ridges } from '../../src/render/valley/land-relief.ts';

test('snowline: snow rests on shelves and exposes steep cliffs in the opening valley', () => {
  const { geometry } = ridges(70, 90);
  const p = geometry.getAttribute('position');
  const n = geometry.getAttribute('normal');
  const c = geometry.getAttribute('color');
  let cliffs = 0, bare = 0, shelves = 0, covered = 0;
  for (let i = 0; i < p.count; i++) {
    const distance = 57 - p.getZ(i);
    const y = p.getY(i);
    if (distance < 4 || distance > 130 || Math.abs(p.getX(i) - 35) > .33 * distance ||
        y < 2 || y - 3 > .35 * distance) continue;
    if (n.getY(i) < .58) {
      cliffs++;
      if (c.getZ(i) < .3) bare++;
    } else if (n.getY(i) > .93) {
      shelves++;
      if (c.getZ(i) > .6) covered++;
    }
  }
  assert.ok(cliffs > 100 && bare > .8 * cliffs, `${bare} of ${cliffs} cliff samples exposed`);
  assert.ok(shelves > 100 && covered > .75 * shelves, `${covered} of ${shelves} shelf samples snow-covered`);
});

test('snowline: the high western ridge has broad shoulders without isolated spikes above the skyline', () => {
  const height = (x: number, z: number) => relief(x, z, 70, 90);
  let peaks = 0, tallest = 0, sharpest = 0;
  for (let z = -188; z <= -70; z += 2) {
    for (let x = -62; x < 18; x += 2) {
      const y = height(x, z);
      if (y < 20) continue;
      if (y > 40) peaks++;
      tallest = Math.max(tallest, y);
      const neighbors = height(x - 2, z) + height(x + 2, z) + height(x, z - 2) + height(x, z + 2);
      sharpest = Math.max(sharpest, Math.abs(y - neighbors / 4));
    }
  }
  assert.ok(peaks > 180, 'preserve a distinct ridge in front of the painted distance');
  assert.ok(sharpest < 5, `isolated height jump of ${sharpest} m at two-metre spacing`);
  assert.ok(tallest < 70, 'leave the upper skyline visible');
});
