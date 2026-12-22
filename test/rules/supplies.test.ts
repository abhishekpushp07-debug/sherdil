import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fireWeapons, vision } from '../../src/core/combat.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { updatePickups, updateScript } from '../../src/core/goals.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { PickupKind, World } from '../../src/core/types.ts';

function fresh(seed = 7): World {
  const world = createWorld(missionById(1), seed, expectedLoadout(1));
  world.pickups = [];
  return world;
}

function collectAtPlayer(world: World, kind: PickupKind): void {
  world.pickups.push({ kind, pos: { ...world.p.pos }, value: 0 });
  updatePickups(world);
}

function assertRifleEffect(world: World, damage: number, rate: number): void {
  const { x, y } = world.p.pos;
  spawn(world, 'bhaari', { x: x + 120, y }, Math.PI, false);
  fireWeapons(world);
  assert.deepEqual(world.shots.map((shot) => shot.damage), [damage]);
  const cooldown = world.p.cd.insas;
  fireWeapons(world);
  assert.equal(world.shots.length, 1);
  assert.ok(Math.abs(cooldown - world.p.cd.insas - rate * DT) < 1e-9);
}

test('power gussa', () => {
  const world = fresh();
  collectAtPlayer(world, 'gussa');
  assert.equal(world.p.gussa, 10);
  assertRifleEffect(world, 18, 2);
});

test('power goli', () => {
  const world = fresh();
  collectAtPlayer(world, 'goli');
  assert.equal(world.p.goli, 6);
  assertRifleEffect(world, 9, 1.5);
});

test('power roshni', () => {
  const world = fresh();
  const fullSight = vision(world);
  const night = missionById(5).modifiers.night;
  assert.ok(night);
  world.m = { ...world.m, modifiers: { ...world.m.modifiers, night: { ...night } } };
  assert.equal(vision(world), night.vision);
  const { x, y } = world.p.pos;
  spawn(world, 'sipahi', { x: x + 100, y }, Math.PI, false);
  spawn(world, 'drone', { x: x - 180, y }, 0, false);
  spawn(world, 'bhaari', { x, y: y + 350 }, -Math.PI / 2, false);

  collectAtPlayer(world, 'roshni');
  assert.equal(world.p.reveal, 12);
  assert.deepEqual(world.enemies.map(({ slow }) => slow), [6, 6, 6]);
  assert.equal(vision(world), fullSight);
});

test('power tiranga', () => {
  const normal = fresh();
  const boosted = fresh();
  boosted.p.hp = 10;
  collectAtPlayer(boosted, 'tiranga');
  assert.equal(boosted.p.hp, boosted.p.maxHp);
  assert.equal(boosted.p.tiranga, 12);

  const input = { mx: 1, my: 0, pick: -1 };
  const start = normal.p.pos.x;
  for (const world of [normal, boosted]) {
    world.m = { ...world.m, obstacles: [] };
    step(world, input);
  }
  const distance = normal.p.pos.x - start;
  assert.ok(distance > 0);
  assert.ok(Math.abs(boosted.p.pos.x - start - 1.15 * distance) < 1e-9);
});

test('power hawai', () => {
  const world = fresh();
  const { x, y } = world.p.pos;
  spawn(world, 'bhaari', { x, y: y - 300 }, 0, false);
  spawn(world, 'sipahi', { x: x + 100, y }, Math.PI, false);

  collectAtPlayer(world, 'hawai');
  assert.equal(world.blasts.length, 9);
  for (const [index, blast] of world.blasts.entries()) {
    const offset = index - 4;
    assert.equal(blast.side, 'us');
    assert.equal(blast.tag, 'hawai');
    assert.deepEqual(blast.pos, { x: x + offset * 120, y });
    assert.equal(blast.r, 120);
    assert.equal(blast.damage, 220);
  }
});

test('power dawai', () => {
  for (const [hp, after] of [[50, 80], [90, 100]] as const) {
    const world = fresh();
    world.p.hp = hp;
    collectAtPlayer(world, 'dawai');
    assert.equal(world.p.hp, after);
    assert.deepEqual(world.pickups, []);
    assert.deepEqual(world.events, [{ type: 'pickup', kind: 'dawai' }]);
  }
});

test('power timers expire', () => {
  const world = fresh();
  const night = missionById(5).modifiers.night;
  assert.ok(night);
  world.m = { ...world.m, waves: [], drops: [], obstacles: [], modifiers: { ...world.m.modifiers, night } };
  for (const kind of ['goli', 'gussa', 'roshni', 'tiranga'] as const) collectAtPlayer(world, kind);
  const deadlines = [['goli', 180], ['gussa', 300], ['reveal', 360], ['tiranga', 360]] as const;

  for (let tick = 1; tick <= 361; tick++) {
    step(world, { mx: 0, my: 0, pick: -1 });
    assert.equal(world.tick, tick);
    for (const [field, deadline] of deadlines) {
      const remaining = world.p[field];
      assert.ok(remaining >= 0, `${field} at tick ${tick}`);
      if (tick < deadline) assert.ok(remaining > 0, `${field} expired early at tick ${tick}`);
      else if (tick === deadline) assert.equal(remaining, 0, `${field} at the deadline`);
      else assert.equal(remaining, 0, `${field} past the next tick`);
    }
  }

  assert.equal(vision(world), night.vision);
  const x = world.p.pos.x;
  step(world, { mx: 1, my: 0, pick: -1 });
  assert.equal(world.p.pos.x - x, 5);
  world.p.cd.insas = 0;
  assertRifleEffect(world, 9, 1);
});

test('crate drop position', () => {
  function drop(world: World) {
    world.m = { ...world.m, drops: [{ t: 0, kind: 'gussa' }], obstacles: [] };
    updateScript(world, 0);
    assert.equal(world.pickups.length, 1);
    assert.equal(world.timers.drop, 1);
    return world.pickups[0]!.pos;
  }

  const center = fresh();
  center.p.pos = { x: center.m.size.w / 2, y: center.m.size.h / 2 };
  const mark = drop(center);
  assert.ok(Math.abs(Math.hypot(mark.x - center.p.pos.x, mark.y - center.p.pos.y) - 190) < 1e-9);

  const clamped = new Set<string>();
  for (let seed = 0; seed < 50; seed++) {
    const world = fresh(seed);
    const { w, h } = world.m.size;
    world.p.pos = { x: seed % 2 === 0 ? 14 : w - 14, y: seed % 4 < 2 ? 14 : h - 14 };
    const { x, y } = drop(world);
    assert.ok(x >= 40 && x <= w - 40 && y >= 40 && y <= h - 40, `seed ${seed}`);
    if (x === 40) clamped.add('left');
    if (x === w - 40) clamped.add('right');
    if (y === 40) clamped.add('top');
    if (y === h - 40) clamped.add('bottom');
  }
  assert.equal(clamped.size, 4);
});

test('crate pickup radius', () => {
  for (const [distance, collected] of [[29.9, true], [30, true], [30.5, false]] as const) {
    const world = fresh();
    world.p.hp = 50;
    const pos = { x: world.p.pos.x + distance, y: world.p.pos.y };
    world.pickups.push({ kind: 'dawai', pos: { ...pos }, value: 0 });
    updatePickups(world);
    assert.equal(world.p.hp, collected ? 80 : 50, `${distance} px`);
    // The outside crate is within magnet range but stays exactly where it was.
    assert.deepEqual(world.pickups, collected ? [] : [{ kind: 'dawai', pos, value: 0 }]);
  }
});
