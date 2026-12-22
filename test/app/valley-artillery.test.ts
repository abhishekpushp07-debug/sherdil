import assert from 'node:assert/strict';
import { test } from 'node:test';
import { BufferAttribute } from 'three';
import { makeArtillery } from '../../src/render/valley/object-machines.ts';
import { release } from '../../src/render/valley/release.ts';

test('artillery: the tube slides in its sleeve while the carriage and crew stay planted', () => {
  const gun = makeArtillery();
  const points = gun.geometry.getAttribute('position');
  assert.ok(points instanceof BufferAttribute);
  const before = points.array.slice();
  gun.recoil(1);
  let moved = 0;
  for (let i = 0; i < points.count; i++) {
    const x = before[i*3]!, y = before[i*3+1]!, z = before[i*3+2]!;
    assert.equal(points.getX(i), x);
    const dz: number = points.getZ(i) - z;
    const dy: number = points.getY(i) - y;
    if (dz === 0 && dy === 0) continue;
    moved++;
    assert.ok(Math.abs(x) <= .095 && y > .71 && z < -.48, 'only the barrel can move');
    assert.ok(dz > .14 && dz < .21 && Math.abs(dy + dz*.10/.67) < 1e-6, 'parallel to the bore');
  }
  assert.ok(moved > 300 && moved < 500);
  assert.equal(points.updateRanges.length, 1);
  assert.equal(points.updateRanges[0]!.count, moved*3);
  const peak = points.array.slice();
  gun.recoil(.4);
  gun.recoil(1);
  assert.deepEqual(points.array, peak);
  gun.recoil(0);
  assert.deepEqual(points.array, before);
  assert.equal(points.updateRanges.length, 1);
  release(gun);
});
