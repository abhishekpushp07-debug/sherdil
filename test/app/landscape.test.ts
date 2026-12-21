import assert from 'node:assert/strict';
import test from 'node:test';
import { Mesh } from 'three';
import { makeLandscape } from '../../src/render/valley/landscape.ts';

test('snow and exposed rock flank the low title camera without closing its skyline', () => {
  const mesh = makeLandscape(28, 36).getObjectByName('Valley ridges');
  assert.ok(mesh instanceof Mesh);
  const position = mesh.geometry.getAttribute('position');
  const color = mesh.geometry.getAttribute('color');
  let left = 0, right = 0, saddle = 0, snow = 0, rock = 0;
  for (let i = 0; i < position.count; i++) {
    const x = position.getX(i), z = position.getZ(i), y = position.getY(i);
    assert.ok(Number.isFinite(x + y + z));
    if (x >= 0 && x <= 28 && z >= 0 && z <= 36) assert.ok(y <= 0);
    if (z >= 0) continue;
    const slope = (y - 1.45) / (8 - z);
    const side = (x - 14) / (8 - z);
    if (Math.abs(side) < .06) saddle = Math.max(slope, saddle);
    if (side < -.18 && side > -.27) left = Math.max(slope, left);
    if (side > .18 && side < .27) right = Math.max(slope, right);
    if (y > 2 && color.getZ(i) > .7) snow++;
    if (y > 2 && color.getZ(i) < .25) rock++;
  }
  assert.ok(left > .1 && right > .1 && saddle < .09);
  assert.ok(snow > 100 && rock > 100);
});
