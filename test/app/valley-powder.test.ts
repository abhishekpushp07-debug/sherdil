import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT, PLAYER } from '../../src/core/data/arsenal.ts';
import { METRE } from '../../src/render/valley/camera.ts';
import { footPowder, powderTrail } from '../../src/render/valley/powder.ts';

const stride = PLAYER.speed * DT / METRE;

test('powder follows a fast planted step away from travel', () => {
  const forward = powderTrail(0.6 * stride, -0.8 * stride, 1);
  assert.ok(forward);
  assert.ok(Math.abs(forward.x + 0.6) < 1e-8);
  assert.ok(Math.abs(forward.z - 0.8) < 1e-8);
  assert.equal(forward.strength, 1);
  assert.deepEqual(powderTrail(0, stride * 2, 2), powderTrail(0, stride, 1));
  const less = powderTrail(0, stride * 0.75, 1);
  assert.ok(less && less.strength > 0 && less.strength < forward.strength);
});

test('powder ignores shuffles, repeated draws and large jumps', () => {
  assert.equal(powderTrail(0, stride * 0.5, 1), null);
  assert.equal(powderTrail(0, 0, 1), null);
  assert.equal(powderTrail(0, stride, 0), null);
  assert.equal(powderTrail(0, stride, -1), null);
  assert.equal(powderTrail(0, stride * 4, 4), null);
  assert.equal(powderTrail(0, stride * 1.5, 1), null);
  assert.equal(powderTrail(0, Number.NaN, 1), null);
});

test('powder batch stores contact points, recycles and settles on the simulation clock', () => {
  const layer = footPowder();
  const trail = powderTrail(0, -stride, 1)!;
  const { mesh } = layer;
  const contact = mesh.geometry.getAttribute('origin');
  assert.equal(mesh.visible, false);
  layer.update(11);
  layer.kick(2, 3, 4, trail);
  assert.deepEqual(Array.from(contact.array.slice(0, 4)), [2, 3, 4, 11]);
  assert.equal(mesh.visible, true);
  assert.equal(mesh.material.depthWrite, false);
  assert.equal(mesh.material.fog, true);
  for (let i = 0; i < 40; i++) layer.kick(i, 5, 6, trail);
  const count = mesh.geometry.instanceCount;
  assert.ok(count > 0 && count <= 60);
  const points = contact.array.slice();
  layer.update(11);
  assert.equal(mesh.geometry.instanceCount, count);
  assert.deepEqual(contact.array, points);
  layer.update(40);
  assert.equal(mesh.visible, false);
  assert.equal(mesh.geometry.instanceCount, 0);
  layer.kick(3, 4, 5, trail);
  assert.deepEqual(Array.from(contact.array.slice(0, 4)), [3, 4, 5, 40]);
  layer.update(2);
  assert.equal(mesh.visible, false);
  mesh.geometry.dispose();
  mesh.material.dispose();
});
