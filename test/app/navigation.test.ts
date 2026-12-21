import assert from 'node:assert/strict';
import { test } from 'node:test';
import { edgeCue } from '../../src/render/navigation.ts';

const camera = { x: 800, y: 1000 };
const safe = { x: 0, y: 164, w: 720, h: 1008 };
const worldPoint = (x: number, y: number) => ({ x: x + camera.x, y: y + camera.y });

test('navigation: edge intersects every side and corner at the full cue inset', () => {
  const player = worldPoint(360, 668);
  for (const x of [38, 360, 682]) {
    for (const y of [202, 668, 1134]) {
      if (x === 360 && y === 668) continue;
      const goal = worldPoint(360 + 2 * (x - 360), 668 + 2 * (y - 668));
      assert.deepEqual(edgeCue(player, goal, camera, safe), { x, y, angle: Math.atan2(y - 668, x - 360) });
    }
  }
});

test('navigation: edge suppresses visible goals, empty space and zero-length bearings', () => {
  const player = worldPoint(30, 56);
  for (const goal of [player, worldPoint(0, 0), worldPoint(720, 1280), worldPoint(719, 1190)]) {
    assert.equal(edgeCue(player, goal, camera, safe), null);
  }
  const outside = worldPoint(-5, 1);
  assert.equal(edgeCue(outside, outside, camera, safe), null);
  assert.equal(edgeCue(player, outside, camera, { ...safe, w: 75 }), null);
});

test('navigation: edge uses the player bearing even with a noncentral origin and camera', () => {
  const player = worldPoint(140, 800);
  const goal = worldPoint(1224, 258);
  assert.deepEqual(edgeCue(player, goal, camera, safe), { x: 682, y: 529, angle: Math.atan2(-1, 2) });
  const high = edgeCue(worldPoint(20, 18), worldPoint(20, -900), camera, safe);
  assert.ok(high);
  assert.equal(high.x, 38);
  assert.equal(high.y, 202);
});
