import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Color, Group, InstancedMesh, Matrix4, Mesh, Vector3 } from 'three';
import { WEAPONS } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { fxNew } from '../../src/render/draw.ts';
import { makeEffects } from '../../src/render/valley/effects.ts';
import { playerView } from '../../src/render/valley/movement.ts';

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

test('valley: hostile and friendly effects use world positions and respect night sight', () => {
  const world = worldFor(12);
  const { x, y } = world.p.pos;
  const shot = { pos: { x: x + 30, y }, vel: { x: 700, y: 0 }, damage: 1, pierce: 0, life: 0.5, r: 4, hit: [] };
  world.shots = [
    { ...shot, side: 'us' },
    { ...shot, side: 'them', pos: { x: x - 30, y } },
    { ...shot, side: 'them', pos: { x: x + 290, y } },
    { ...shot, side: 'rock', r: 24 },
  ];
  world.blasts = [
    { side: 'them', pos: { x, y }, r: 80, fuse: 0.5, total: 1, damage: 4, tag: 'shell' },
    { side: 'us', pos: { x, y: y - 350 }, r: 80, fuse: 0.5, total: 1, damage: 4, tag: 'grenade' },
  ];
  const enemy = worldFor(10).enemies[0];
  assert.ok(enemy);
  world.enemies = [
    { ...enemy, pos: { x: x + 30, y }, aimAt: { x: x + 500, y } },
    { ...enemy, pos: { x: x + 290, y }, aimAt: { x, y } },
  ];
  const fx = fxNew(false);
  fx.rails.push({ side: 'us', a: { x, y }, b: { x: x + 500, y }, age: 0.02 });
  const effects = makeEffects();
  effects.update(world, fx);

  const tracers = instanced(effects.root, 'shot-tracers');
  const us = new Color();
  const them = new Color();
  assert.equal(tracers.count, 2);
  tracers.getColorAt(0, us);
  tracers.getColorAt(1, them);
  assert.ok(us.g > them.g);
  assert.equal(instanced(effects.root, 'rockfall').count, 1);
  assert.equal(instanced(effects.root, 'blast-warning').count, 1);
  assert.equal(instanced(effects.root, 'blast-charge').count, 1);

  for (const name of ['aim-warning', 'rail-streaks']) {
    const line = instanced(effects.root, name);
    assert.equal(line.count, 1);
    const endpoint = new Vector3(0, 0, 0.5).applyMatrix4(matrixOf(line));
    assert.ok(Math.abs(endpoint.x - (x + 260) / 20) < 0.00001);
    assert.ok(Math.abs(endpoint.z - y / 20) < 0.00001);
  }
});

test('valley: blast warnings keep a contrasted rim and grow with the fuse', () => {
  const world = worldFor(1);
  world.blasts.push({ side: 'them', pos: { ...world.p.pos }, r: 80, fuse: 1, total: 1, damage: 4, tag: 'shell' });
  const effects = makeEffects(), fx = fxNew(false);
  const rim = instanced(effects.root, 'blast-warning');
  const charge = instanced(effects.root, 'blast-charge');
  effects.update(world, fx);
  assert.equal(rim.count, 1);
  assert.equal(charge.count, 0);
  rim.geometry.computeBoundingBox();
  assert.equal(rim.geometry.boundingBox?.max.x, 1);
  const hues = rim.geometry.getAttribute('color').array;
  assert.ok(hues.some(shade => shade <= 0.1) && hues.some(shade => shade >= 0.95));
  const radius = (mesh: InstancedMesh) => new Vector3().setFromMatrixScale(matrixOf(mesh)).x;
  assert.equal(radius(rim), 4);

  const blast = world.blasts[0]!;
  for (const fuse of [0.75, 0.25]) {
    blast.fuse = fuse;
    effects.update(world, fx);
    assert.equal(rim.count, 1);
    assert.equal(radius(rim), 4);
    assert.equal(charge.count, 1);
    assert.equal(radius(charge), 4 * (1 - fuse));
  }
  blast.fuse = 0;
  effects.update(world, fx);
  assert.equal(rim.count, 0);
  assert.equal(charge.count, 0);
});

test('valley: pooled combat effects age out without rewriting snapshots', () => {
  const world = worldFor(1);
  const { x, y } = world.p.pos;
  world.shots = [{ side: 'us', pos: { x, y }, vel: { x: 450, y: 0 }, damage: 1, pierce: 0, life: 0.25, r: 4, hit: [] }];
  world.blasts = [{ side: 'them', pos: { x, y }, r: 100, fuse: 0.5, total: 1, damage: 3, tag: 'shell' }];
  world.p.weapons.bayonet = 1;
  const fx = fxNew(false);
  fx.booms.push({ x, y, r: 60, age: 0.05 });
  fx.rails.push({ side: 'them', a: { x, y }, b: { x: x + 40, y }, age: 0.05 });
  Object.assign(fx.sparks[0]!, { x, y, vx: 0, vy: 0, life: 0.05, color: '#887766', r: 3 });
  const effects = makeEffects();
  const worldBefore = structuredClone(world);
  const fxBefore = structuredClone(fx);
  effects.update(world, fx);
  assert.deepEqual(world, worldBefore);
  assert.deepEqual(fx, fxBefore);

  const live: [string, number][] = [
    ['shot-tracers', 1], ['blast-warning', 1], ['blast-charge', 1], ['blast-plumes', 2],
    ['rail-streaks', 1], ['impact-sparks', 2], ['bayonet-orbit', (WEAPONS.bayonet.levels[0]?.count ?? 0) * 2],
  ];
  for (const [name, count] of live) assert.equal(instanced(effects.root, name).count, count);

  const shot = world.shots[0];
  const blast = world.blasts[0];
  const boom = fx.booms[0];
  const rail = fx.rails[0];
  const spark = fx.sparks[0];
  assert.ok(shot && blast && boom && rail && spark);
  const tracers = instanced(effects.root, 'shot-tracers');
  world.shots = Array.from({ length: 300 }, () => ({ ...shot }));
  effects.update(world, fx);
  assert.equal(tracers.count, tracers.instanceMatrix.count);

  world.shots = [{ ...shot, life: 0 }];
  blast.fuse = 0;
  boom.age = 0.4;
  rail.age = 0.18;
  spark.life = 0;
  world.p.weapons.bayonet = 0;
  effects.update(world, fx);
  for (const [name] of live) assert.equal(instanced(effects.root, name).count, 0);
  assert.equal(instanced(effects.root, tracers.name), tracers);
});

test('valley: INSAS tracers clear the barrel and retain the live projectile path', () => {
  const w = worldFor(1), fx = fxNew(false);
  const player = playerView();
  const flash = player.flash;
  assert.ok(flash);
  const effects = makeEffects(flash), plain = makeEffects();
  const stream = instanced(effects.root, 'shot-tracers');
  const original = instanced(plain.root, 'shot-tracers');
  spawn(w, 'bhaari', { x: w.p.pos.x - 300, y: w.p.pos.y - 50 }, 0, false);
  player.update(w);
  for (let tick = 1; tick <= 7; tick++) {
    step(w, { mx: -1, my: 0, pick: -1 });
    w.events = [];
    const shot = w.shots[0];
    assert.ok(shot && shot.src === 'insas');
    const before = structuredClone(w);
    player.update(w);
    effects.update(w, fx);
    plain.update(w, fx);
    assert.deepEqual(w, before);
    assert.equal(original.count, 1);
    if (tick === 1) {
      assert.ok(flash.visible);
      assert.equal(stream.count, 0);
      continue;
    }
    assert.equal(stream.count, 1);
    const tip = new Vector3(0, 0, .5).applyMatrix4(matrixOf(stream));
    assert.ok(Math.abs(tip.x - shot.pos.x / 20) < .00001);
    assert.ok(Math.abs(tip.z - shot.pos.y / 20) < .00001);
    if (tick === 2) assert.ok(Math.abs(tip.y - flash.getWorldPosition(new Vector3()).y) < .00001);
    if (tick >= 6) assert.deepEqual(matrixOf(stream), matrixOf(original));
  }
});

test('valley: the lock warning has gaps and both endpoints match the continuous shot', () => {
  const effects = makeEffects();
  for (const [name, expected] of [['aim-warning', 18], ['rail-streaks', 1]] as const) {
    const mesh = instanced(effects.root, name);
    const pos = mesh.geometry.getAttribute('position');
    const ends = new Set<number>();
    for (let i = 0; i < pos.count; i++) ends.add(pos.getZ(i));
    assert.equal(ends.size, 2 * expected);
    assert.ok(Math.abs(Math.min(...ends) + .5) < 1e-6);
    assert.ok(Math.abs(Math.max(...ends) - .5) < 1e-6);
  }
});
