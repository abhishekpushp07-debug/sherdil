import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Group } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { screenPoint } from '../../src/render/valley/camera.ts';
import { performer, playerView } from '../../src/render/valley/movement.ts';

test('valley motion follows live travel without modifying the player or drifting on pause', () => {
  const w = createWorld(missionById(2), 7, expectedLoadout(2));
  const view = playerView();
  view.update(w);
  const start = screenPoint(view.camera, w.p.pos);
  const z = view.root.position.z;
  for (let i = 0; i < 20; i++) {
    step(w, { mx: 0, my: -1, pick: -1 });
    view.update(w);
  }
  assert.ok(view.root.position.z < z - 1);
  assert.equal(view.root.position.z, w.p.pos.y / 20);
  const end = screenPoint(view.camera, w.p.pos);
  assert.ok(start && end && Math.hypot(end.x - start.x, end.y - start.y) < 1e-6);
  const before = structuredClone(w);
  const pose = () => view.root.getObjectsByProperty('type', 'Bone').map(b => b.rotation.toArray());
  const held = pose();
  assert.ok(held.length > 10);
  view.update(w);
  assert.deepEqual(pose(), held);
  assert.deepEqual(w, before);
});

test('valley motion separates retry, recoil, carrying, travel, stopping and a new pooled occupant', () => {
  const frames: [number, number, number, boolean][] = [];
  const actor = performer({ root: new Group(), pose: (...args) => { frames.push(args); }, dispose() {} });
  const north = -Math.PI / 2;
  actor.place(0, { x: 0, y: 0 }, north, 0.1);
  actor.place(3, { x: 15, y: 0 }, north, 0.1, false, true);
  assert.ok(frames[1]![1] > 0.9 && frames[1]![2] === 0);
  assert.equal(actor.root.rotation.y, north);
  actor.place(7, { x: 15, y: 0 }, north, 0.6, true);
  assert.deepEqual(frames[2]!.slice(1), [0, 1, true]);
  actor.place(7, { x: 15, y: 0 }, north, 0.6);
  assert.equal(frames.length, 3);
  actor.reset();
  actor.place(7, { x: 700, y: 320 }, north, 0);
  assert.deepEqual(frames[3]!.slice(1), [0, 0, false]);
});
