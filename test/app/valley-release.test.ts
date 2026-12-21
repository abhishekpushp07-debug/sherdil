import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Group, InstancedMesh, Mesh, MeshStandardMaterial, PlaneGeometry, Texture } from 'three';
import { release } from '../../src/render/valley/release.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { fxNew } from '../../src/render/draw.ts';
import { missionScene } from '../../src/render/valley/mission.ts';

test('valley release drops pooled instances and nested shared resources exactly once', () => {
  const root = new Group();
  const nested = new Group();
  root.add(nested);
  const map = new Texture();
  const surface = new MeshStandardMaterial({ map, bumpMap: map });
  const plane = new PlaneGeometry();
  const pool = new InstancedMesh(plane, surface, 3);
  nested.add(pool, new Mesh(plane, [surface, surface]));
  const counts = [0, 0, 0, 0];
  map.addEventListener('dispose', () => counts[0]!++);
  plane.addEventListener('dispose', () => counts[1]!++);
  surface.addEventListener('dispose', () => counts[2]!++);
  pool.addEventListener('dispose', () => counts[3]!++);
  release(root);
  release(root);
  assert.deepEqual(counts, [1, 1, 1, 1]);
  assert.equal(root.children.length, 0);
});

test('valley scene updates and disposal preserve the simulation, effects, camera and replay', () => {
  const w = createWorld(missionById(1), 1999, expectedLoadout(1));
  const fx = fxNew(false);
  const before = structuredClone({ w, fx });
  // Texture dimensions suffice. This check does not use a DOM or upload to the GPU.
  const view = missionScene({ width: 1536, height: 1024 } as HTMLImageElement, w);
  view.update(fx);
  const camera = view.camera.matrixWorld.toArray();
  for (let i = 0; i < 3; i++) view.update(fx);
  assert.deepEqual(view.camera.matrixWorld.toArray(), camera);
  assert.deepEqual({ w, fx }, before);
  view.dispose();
  release(view.scene);
  const input = { mx: 0, my: -1, pick: -1 };
  step(w, input);
  step(before.w, input);
  assert.deepEqual(w, before.w);
});
