import assert from 'node:assert/strict';
import test from 'node:test';
import { Box3, MeshStandardMaterial } from 'three';
import { makePost } from '../../src/render/valley/object-structures.ts';

test('outpost: snow pitches away from the ridge inside the collision circle in one draw', () => {
  const post = makePost(2.3, 1);
  const roof = new Box3().setFromObject(post).max.y;
  const pos = post.geometry.getAttribute('position');
  const tint = post.geometry.getAttribute('color');
  const sides = new Set<number>();
  assert.ok(roof > 2.9 && roof < 3.6);
  assert.ok(post.material instanceof MeshStandardMaterial && post.material.map);
  assert.ok(pos.count < 16000 && post.children.length === 0);
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), y = pos.getY(i);
    assert.ok(Math.hypot(x, pos.getZ(i)) <= 2.31);
    if (Math.abs(x) > 1.45 && tint.getZ(i) > .57 && y > 1.9 && y < roof - .55) sides.add(Math.sign(x));
  }
  assert.deepEqual([...sides].sort(), [-1, 1]);
});
