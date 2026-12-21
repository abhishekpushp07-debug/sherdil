import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Group, InstancedMesh, Matrix4, Mesh } from 'three';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { fxNew } from '../../src/render/draw.ts';
import { makeEffects } from '../../src/render/valley/effects.ts';

const worldFor = (id: number) => createWorld(missionById(id), 1999, loadoutFor([], 0));

function instanced(root: Group, name: string): InstancedMesh {
  const mesh = root.getObjectByName(name);
  assert.ok(mesh instanceof InstancedMesh);
  return mesh;
}

function matrixOf(mesh: InstancedMesh, index = 0): Matrix4 {
  const matrix = new Matrix4();
  mesh.getMatrixAt(index, matrix);
  return matrix;
}

test('valley: delivery moves the active ring and preserves partial hold progress', () => {
  const world = worldFor(2);
  const { objective } = world.m;
  assert.equal(objective.kind, 'deliver');
  const fx = fxNew(false);
  const effects = makeEffects();
  const ring = instanced(effects.root, 'objective-ring');
  const progress = effects.root.getObjectByName('objective-progress');
  assert.ok(progress instanceof Mesh);

  for (const [step, stop] of objective.stops.entries()) {
    world.goal.step = step;
    world.goal.hold = objective.holdSeconds / 2;
    world.p.pos = { x: stop.x, y: stop.y + 120 };
    effects.update(world, fx);
    assert.equal(ring.count, 1);
    assert.equal(matrixOf(ring).elements[12], stop.x / 20);
    assert.equal(matrixOf(ring).elements[14], stop.y / 20);
    assert.equal(progress.visible, true);
    assert.equal(progress.geometry.drawRange.count, 24 * 6);
  }

  world.goal.step = objective.stops.length;
  effects.update(world, fx);
  assert.equal(ring.count, 0);
  assert.equal(progress.visible, false);
});

test('valley: rescue and climb markers respond to carry, sight, and completion', () => {
  const rescue = worldFor(14);
  const { objective } = rescue.m;
  assert.equal(objective.kind, 'rescue');
  const effects = makeEffects();
  const fx = fxNew(false);
  const ring = instanced(effects.root, 'objective-ring');
  effects.update(rescue, fx);
  assert.equal(ring.count, 0);

  const casualty = objective.casualties[0];
  assert.ok(casualty);
  rescue.p.pos = { ...casualty };
  effects.update(rescue, fx);
  assert.equal(ring.count, 1);
  assert.equal(matrixOf(ring).elements[12], casualty.x / 20);
  rescue.p.carrying = 1;
  rescue.goal.step = 1;
  rescue.p.pos = { ...objective.base };
  effects.update(rescue, fx);
  assert.equal(ring.count, 1);
  assert.equal(matrixOf(ring).elements[14], objective.base.y / 20);

  const border = instanced(effects.root, 'objective-border');
  effects.update(worldFor(6), fx);
  assert.equal(border.count, 4);

  const climb = worldFor(9);
  const summit = climb.m.objective;
  assert.equal(summit.kind, 'climb');
  climb.p.pos.y = summit.summitY + 100;
  effects.update(climb, fx);
  assert.equal(border.count, 1);
  assert.equal(matrixOf(border).elements[14], summit.summitY / 20);
  climb.p.pos.y = summit.summitY;
  effects.update(climb, fx);
  assert.equal(border.count, 0);
});

test('valley: pickups are reused, culled in darkness, and cleared when collected', () => {
  const world = worldFor(12);
  const { x, y } = world.p.pos;
  world.pickups = [
    { kind: 'dawai', pos: { x: x + 40, y }, value: 1 },
    { kind: 'goli', pos: { x: x - 40, y: y - 350 }, value: 1 },
    { kind: 'roshni', pos: { x, y: y - 40 }, value: 1 },
  ];
  const fx = fxNew(false);
  const effects = makeEffects();
  const cases = instanced(effects.root, 'pickup-cases');
  const canisters = instanced(effects.root, 'pickup-canisters');
  const before = structuredClone(world);
  effects.update(world, fx);
  assert.deepEqual(world, before);
  assert.equal(cases.count, 2);
  assert.equal(canisters.count, 3);
  assert.equal(matrixOf(cases).elements[12], (x + 40) / 20);

  world.p.reveal = 1;
  effects.update(world, fx);
  assert.equal(cases.count, 4);
  assert.equal(instanced(effects.root, cases.name), cases);

  world.pickups = [];
  effects.update(world, fx);
  assert.equal(cases.count, 0);
  assert.equal(canisters.count, 0);
});
