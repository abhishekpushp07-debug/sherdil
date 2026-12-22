import assert from 'node:assert/strict';
import { test } from 'node:test';
import { InstancedMesh, Matrix4, MeshStandardMaterial, Vector3 } from 'three';
import { vision } from '../../src/core/combat.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { updateGoal } from '../../src/core/goals.ts';
import { createWorld } from '../../src/core/sim.ts';
import { follow, METRE, valleyCamera } from '../../src/render/valley/camera.ts';
import { supplyView } from '../../src/render/valley/supply.ts';

const worldFor = (id: number) => createWorld(missionById(id), 7, expectedLoadout(id));

function position(mesh: InstancedMesh, instance = 0): Vector3 {
  const matrix = new Matrix4();
  mesh.getMatrixAt(instance, matrix);
  return new Vector3().setFromMatrixPosition(matrix);
}

test('valley supply: settled goods persist after a stop and hold progress never drifts', () => {
  const world = worldFor(2);
  const { objective } = world.m;
  assert.equal(objective.kind, 'deliver');
  const stop = objective.stops[0]!;
  world.p.pos = { ...stop };
  const supply = supplyView(objective);
  const [shelters, cargo] = supply.root.children;
  assert.equal(supply.root.children.length, 4);
  assert.ok(shelters instanceof InstancedMesh && cargo instanceof InstancedMesh);
  const update = () => supply.update(world, vision(world));

  update();
  assert.ok(shelters.count >= 1);
  assert.equal(cargo.count, 1);
  const station = position(shelters);
  assert.ok(Math.abs(station.x - stop.x / METRE) > 2);
  const initial = position(cargo);

  world.goal.hold = objective.holdSeconds * 0.5;
  const snapshot = structuredClone(world);
  update();
  const halfway = position(cargo);
  assert.ok(halfway.z < initial.z);
  assert.equal(halfway.y, initial.y);
  update();
  assert.deepEqual(position(cargo), halfway);
  assert.deepEqual(world, snapshot);

  world.goal.hold = objective.holdSeconds;
  updateGoal(world, 1);
  assert.equal(world.goal.step, 1);
  assert.equal(world.goal.hold, 0);
  update();
  assert.equal(cargo.count, 2);
  const settled = position(cargo);
  assert.ok(settled.z < halfway.z);
  assert.equal(settled.y, initial.y);
  world.goal.hold = objective.holdSeconds * 0.6;
  update();
  assert.deepEqual(position(cargo), settled);
});

test('valley supply: night visibility follows the core radius and flares', () => {
  const world = worldFor(12);
  const { objective } = world.m;
  assert.equal(objective.kind, 'deliver');
  const supply = supplyView(objective);
  const [shelters, cargo] = supply.root.children;
  assert.ok(shelters instanceof InstancedMesh && cargo instanceof InstancedMesh);

  supply.update(world, vision(world));
  assert.equal(shelters.count, 0);
  assert.equal(cargo.count, 0);
  const stop = objective.stops[0]!;
  world.p.pos = { x: stop.x, y: stop.y + 280 };
  supply.update(world, vision(world));
  assert.equal(shelters.count, 0);

  world.goal.flare = 1;
  supply.update(world, vision(world));
  assert.ok(shelters.count > 0);
  assert.equal(cargo.count, 1);
  world.goal.flare = 0;
  world.p.pos = { ...stop };
  supply.update(world, vision(world));
  assert.equal(shelters.count, 1);
  assert.equal(cargo.count, 1);
});

test('valley supply: a cache fades for the Wide and Close boot sightlines', () => {
  const world = worldFor(2);
  const { objective } = world.m;
  assert.equal(objective.kind, 'deliver');
  const supply = supplyView(objective), camera = valleyCamera();
  const [solid, , faded] = supply.root.children;
  assert.ok(solid instanceof InstancedMesh && faded instanceof InstancedMesh);
  assert.equal(faded.geometry, solid.geometry);
  assert.ok(faded.material instanceof MeshStandardMaterial);
  assert.ok(faded.material.transparent && faded.material.opacity < 0.25 && !faded.material.depthWrite);

  for (const close of [false, true]) {
    world.p.pos = { x: 600, y: 650 };
    follow(camera, world.p.pos, Infinity, close);
    const before = structuredClone(world);
    supply.update(world, vision(world), camera.position);
    assert.equal(faded.count, 1);
    const station = position(faded);
    assert.deepEqual(world, before);

    world.p.pos.x += 85;
    follow(camera, world.p.pos, Infinity, close);
    supply.update(world, vision(world), camera.position);
    assert.equal(faded.count, 0);
    const restored: Vector3[] = Array.from({ length: solid.count }, (_, index) => position(solid, index));
    assert.ok(restored.some(location => location.equals(station)));
  }
});

test('valley supply: an active crate restores opacity when the player leaves its path', () => {
  const world = worldFor(2);
  const { objective } = world.m;
  assert.equal(objective.kind, 'deliver');
  const stop = objective.stops[0]!;
  world.p.pos = { x: stop.x + 47, y: stop.y - 25 };
  const supply = supplyView(objective), camera = valleyCamera();
  const [, solid, fadedCache, fadedCargo] = supply.root.children;
  assert.ok(solid instanceof InstancedMesh && fadedCache instanceof InstancedMesh && fadedCargo instanceof InstancedMesh);
  const update = () => {
    follow(camera, world.p.pos, Infinity, true);
    supply.update(world, vision(world), camera.position);
  };
  update();
  assert.equal(fadedCache.count, 0);
  assert.equal(solid.count, 0);
  assert.equal(fadedCargo.count, 1);
  const crate = position(fadedCargo);
  world.p.pos.x += 45;
  update();
  assert.equal(fadedCargo.count, 0);
  assert.equal(solid.count, 1);
  assert.deepEqual(position(solid), crate);
});
