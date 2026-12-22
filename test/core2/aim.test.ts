import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import { CROUCH_TICKS2, DT2, PLAYER2 } from '../../src/core2/data/index.ts';
import { range } from '../../src/core2/scenarios/range.ts';
import { step2 } from '../../src/core2/step.ts';
import { createWorld2 } from '../../src/core2/world.ts';
import { WEAPONS2 } from '../../src/core2/data/weapons.ts';

test('aim: range factor falls from r_opt to r_max', async () => {
  const { rangeFactor } = await import('../../src/core2/aim.ts');
  const { insas, khukri } = WEAPONS2;
  for (const [metres, factor] of [
    [0, 1], [45, 1], [77.5, 0.675], [110, 0.35], [126, 0.35],
    [126.5, 0.35], [126.50000000000001, 0], [127, 0],
  ] as const) {
    assert.equal(rangeFactor(insas, metres), factor, `${metres} m`);
  }

  const boost = 1.15;
  assert.equal(rangeFactor(insas, 51, boost), 1);
  assert.equal(rangeFactor(insas, 51.75, boost), 1);
  assert.ok(Math.abs(rangeFactor(insas, 89.125, boost) - 0.675) < 1e-12);
  assert.equal(rangeFactor(insas, 126.5, boost), 0.35);
  assert.equal(rangeFactor(insas, 145.475, boost), 0.35);
  assert.equal(rangeFactor(insas, 145.47500000000002, boost), 0);

  // Equal optimal and maximum range leaves no interpolation interval.
  assert.equal(rangeFactor(khukri, 1.6), 1);
  assert.equal(rangeFactor(khukri, 1.7), 0.35);
});

test('aim: stance and movement factors', async () => {
  const { stanceFactor, moveFactor } = await import('../../src/core2/aim.ts');
  assert.equal(stanceFactor('stand'), 1);
  assert.equal(stanceFactor('crouch'), 1.15);
  assert.equal(stanceFactor('prone'), 1.3);

  const world = createWorld2(range(), 7);
  const { soldier } = world;
  const { insas, pistol } = WEAPONS2;
  assert.equal(moveFactor(insas, soldier.gait), 1);
  for (const [mx, sprint, gait, rifleFactor, pistolFactor] of [
    [0, false, 'still', 1, 1],
    [0.4, false, 'walk', 0.7, 0.85],
    [1, false, 'run', 0.35, 0.425],
    [1, true, 'sprint', 0, 0],
  ] as const) {
    step2(world, { ...NEUTRAL, mx, sprint });
    assert.equal(soldier.gait, gait);
    assert.equal(moveFactor(insas, soldier.gait), rifleFactor);
    assert.equal(moveFactor(pistol, soldier.gait), pistolFactor);
  }

  const startX = soldier.pos.x;
  for (let tick = 0; tick < CROUCH_TICKS2; tick++) {
    step2(world, { ...NEUTRAL, mx: 1, stance: tick === 0 ? 'crouch' : null });
  }
  assert.ok(soldier.pos.x > startX);
  assert.equal(soldier.stance, 'crouch');
  assert.equal(stanceFactor(soldier.stance), 1.15);
  assert.equal(soldier.gait, 'walk');
  assert.equal(moveFactor(insas, soldier.gait), 0.7);
  assert.equal(moveFactor(pistol, soldier.gait), 0.85);
});

test('aim: target state sets the factor', async () => {
  const { targetFactor } = await import('../../src/core2/aim.ts');
  const { makeCover } = await import('../../src/core2/cover.ts');
  const world = createWorld2(range(), 7);
  const { soldier } = world;
  const [foe] = world.foes;
  assert.ok(foe);
  world.cover = [];
  soldier.pos = { x: 20, y: 10 };
  foe.pos = { x: 10, y: 10 };
  const factor = () => targetFactor(world, soldier, foe);

  assert.equal(factor(), 1);
  for (const [x, y, expected] of [
    [0, 0.99, 1], [0, 1, 1], [0, 1.01, 0.8], [0, -2, 0.8],
    [-2, 0, 1], [2, 0, 1], [-2, 2, 1], [2, 2, 1],
    [-2, 2.01, 0.8], [2, -2.01, 0.8], [2, 1.99, 1],
  ] as const) {
    foe.vel = { x, y };
    assert.equal(factor(), expected, `velocity ${x}, ${y}`);
  }

  foe.vel = { x: 0, y: 2 };
  foe.stance = 'prone';
  assert.equal(factor(), 0.7);
  foe.posture = 'peek';
  assert.equal(factor(), 0.5);

  foe.posture = 'shield';
  for (const [angle, expected] of [
    [0, 0], [Math.PI / 3, 0], [-Math.PI / 3, 0], [Math.PI / 3 + 1e-6, 0.7], [Math.PI, 0.7],
  ] as const) {
    foe.facing = angle;
    assert.equal(factor(), expected, `shield facing ${angle}`);
  }

  const wall = { kind: 'box', x: 14, y: 9, w: 1, h: 2 } as const;
  foe.stance = 'stand';
  foe.posture = 'peek';
  world.cover = [makeCover('rock', wall, 20), makeCover('brick_wall', { ...wall, y: 12 }, 21)];
  assert.equal(factor(), 0.5);
  world.cover = [makeCover('brick_wall', wall, 20)];
  assert.equal(factor(), 0);

  world.cover = [];
  soldier.vel = { x: 0, y: -2 };
  assert.equal(targetFactor(world, foe, soldier), 0.8);
});

test('aim: hit chance is the documented formula', async () => {
  const { hitChance } = await import('../../src/core2/aim.ts');
  const { makeCover } = await import('../../src/core2/cover.ts');
  const world = createWorld2({ ...range(), size: { w: 200, h: 120 }, cover: [] }, 7);
  const { soldier } = world;
  const foe = world.foes[0]!;
  const { insas } = WEAPONS2;
  soldier.pos = { x: 10, y: 20 };
  soldier.gait = 'still';
  soldier.stance = 'crouch';
  foe.pos = { x: 55, y: 20 };
  const hill = { shape: { kind: 'circle', ...soldier.pos, r: 2 }, surface: 'ground', ground: 3 } as const;
  const chance = (bloom = 0) => hitChance(world, soldier, foe, insas, bloom);
  const close = (actual: number, expected: number) => assert.ok(Math.abs(actual - expected) < 1e-12);

  close(chance(), 0.851);
  world.zones = [hill];
  assert.equal(chance(), 0.95);
  soldier.stance = 'stand';
  close(chance(), 0.74 * 1.15); // Height improves accuracy even inside both optimal ranges.

  foe.pos.x = 87.5;
  const boostedRange = 1 - 0.65 * (77.5 - 51.75) / (126.5 - 51.75);
  close(chance(), 0.74 * 1.15 * boostedRange);
  world.zones = [];
  close(chance(), 0.74 * 0.675);
  soldier.stance = 'crouch';
  soldier.gait = 'walk';
  foe.posture = 'peek';
  close(chance(0.2), 0.74 * 0.675 * 1.15 * insas.move * 0.8 * 0.5);
  assert.equal(chance(0.999), 0.02);
  soldier.gait = 'sprint';
  assert.equal(chance(), 0);

  soldier.gait = 'still';
  for (const action of ['roll', 'climb'] as const) {
    soldier.action = action;
    assert.equal(chance(), 0);
  }
  soldier.action = 'none';
  soldier.stance = 'stand';
  foe.posture = 'open';
  foe.pos.x = 140;
  assert.equal(chance(), 0);
  world.zones = [hill];
  close(chance(), 0.74 * 1.15 * 0.35);
  world.zones = [];
  foe.pos.x = 55;
  world.cover = [makeCover('brick_wall', { kind: 'box', x: 30, y: 19, w: 1, h: 2 }, 10)];
  assert.equal(chance(), 0);
  assert.equal(hitChance(world, foe, soldier, insas), 0);
  world.cover = [];
  close(hitChance(world, foe, soldier, insas), 0.74);
});

test('aim: moving target uses resolved velocity', async () => {
  const { targetFactor } = await import('../../src/core2/aim.ts');
  const { canSee } = await import('../../src/core2/vision.ts');
  const scenario = range();
  const world = createWorld2({
    ...scenario,
    soldier: { x: 20, y: 20 },
    cover: [{ kind: 'brick_wall', shape: { kind: 'box', x: 20.6, y: 18, w: 1, h: 4 } }],
    foes: [{ id: 5, kind: 'bandookchi', pos: { x: 20, y: 10 }, routine: { k: 'stand' } }],
  }, 7);
  const { soldier } = world;
  const [foe] = world.foes;
  assert.ok(foe);
  foe.facing = Math.PI / 2;
  const east = { ...NEUTRAL, mx: 1 };
  const factor = () => {
    assert.equal(canSee(world, foe, soldier), true);
    return targetFactor(world, foe, soldier);
  };

  step2(world, east);
  const velocity = soldier.vel;
  assert.ok(velocity);
  assert.ok(Math.abs(velocity.x - PLAYER2.run) < 1e-12);
  assert.equal(velocity.y, 0);
  assert.equal(factor(), 0.8);

  step2(world, NEUTRAL);
  assert.equal(soldier.vel, velocity);
  assert.deepEqual(velocity, { x: 0, y: 0 });
  assert.equal(factor(), 1);

  const startX = soldier.pos.x;
  step2(world, east);
  assert.equal(soldier.coverBumped, true);
  assert.equal(velocity.x, (soldier.pos.x - startX) / DT2);
  assert.ok(velocity.x > 1 && velocity.x < PLAYER2.run);
  assert.equal(velocity.y, 0);
  assert.equal(factor(), 0.8);

  const contact = { ...soldier.pos };
  step2(world, east);
  assert.equal(soldier.coverBumped, true);
  assert.equal(soldier.gait, 'still');
  assert.deepEqual(soldier.pos, contact);
  assert.equal(soldier.vel, velocity);
  assert.deepEqual(velocity, { x: 0, y: 0 });
  assert.equal(factor(), 1);
  step2(world, { ...NEUTRAL, my: 0.8 });
  assert.equal(soldier.vel, velocity);
  assert.equal(velocity.x, 0);
  assert.ok(Math.abs(velocity.y - PLAYER2.run) < 1e-12);
  assert.equal(factor(), 1);
  assert.equal(world.tick, 5);
});

test('aim: threat rule picks the target', async () => {
  const { readFileSync } = await import('node:fs');
  const { pickTarget, hitChance, sightLimit } = await import('../../src/core2/aim.ts');
  const { SIGHT_LIMIT } = await import('../../src/core2/data/index.ts');
  const { makeCover } = await import('../../src/core2/cover.ts');
  const view = JSON.parse(readFileSync(new URL('../../design2/view.json', import.meta.url), 'utf8'));
  assert.deepEqual(SIGHT_LIMIT, view.limit);
  assert.match(readFileSync(new URL('../../docs/v2/ACCURACY.md', import.meta.url), 'utf8'), /^## Target rule$/m);

  const world = createWorld2({ ...range(), size: { w: 300, h: 120 }, cover: [] }, 7);
  const { soldier, foes } = world;
  const { gun, aim } = soldier;
  const [near, far, outside] = foes;
  assert.ok(gun && aim && near && far && outside);
  assert.equal(sightLimit(gun), 80);
  assert.equal(sightLimit({ ...gun, id: 'dmr' }), 140);
  assert.equal(sightLimit({ ...gun, id: 'sniper' }), 220);
  assert.equal(sightLimit({ ...gun, id: 'rocket' }), 140);
  soldier.pos = { x: 10, y: 20 };
  near.pos = { x: 25, y: 20 };
  far.pos = { x: 70, y: 20 };
  outside.pos = { x: 95, y: 20 };
  const pick = () => pickTarget(world);
  assert.equal(pick(), null);
  world.visible = [near.id, far.id, outside.id];
  far.aiming = true;
  assert.equal(pick(), far.id);
  aim.target = far.id;
  near.aiming = true;
  assert.equal(pick(), far.id);
  far.aiming = false;
  assert.equal(pick(), near.id);
  near.aiming = false;
  assert.equal(pick(), far.id);

  aim.target = null;
  near.posture = 'peek';
  far.pos.x = 29.99;
  assert.equal(pick(), far.id);
  far.pos.x = 30;
  assert.equal(pick(), near.id);
  far.pos.x = 29.99;
  near.posture = 'open';
  foes.reverse();
  assert.equal(pick(), Math.min(near.id, far.id));

  aim.target = near.id;
  near.hp = 0;
  assert.equal(pick(), far.id);
  far.surrendered = true;
  assert.ok(hitChance(world, soldier, outside, WEAPONS2.insas) > 0);
  assert.equal(pick(), null);
  outside.pos.x = 90;
  assert.equal(pick(), outside.id);
  world.cover = [makeCover('brick_wall', { kind: 'box', x: 50, y: 19, w: 1, h: 2 }, 10)];
  assert.equal(pick(), null);
  world.cover = [];
  outside.pos.x = 95;
  gun.id = 'dmr';
  assert.equal(pick(), outside.id);
  world.visible = [];
  assert.equal(pick(), null);
  world.visible = [outside.id];
  soldier.gun = null;
  assert.equal(pick(), null);
});

test('aim: a tapped target holds until dead or hidden', () => {
  const scenario = range();
  const world = createWorld2({
    ...scenario,
    soldier: { x: 20, y: 20 },
    cover: [{ id: 8, kind: 'brick_wall', shape: { kind: 'box', x: 38, y: 19, w: 1, h: 2 } }],
    foes: [
      { id: 5, kind: 'bandookchi', pos: { x: 28, y: 25 }, routine: { k: 'stand' } },
      { id: 6, kind: 'bandookchi', pos: { x: 48, y: 20 }, routine: { k: 'stand' } },
    ],
  }, 7);
  const { soldier, cover } = world;
  const { aim } = soldier;
  const [near, far] = world.foes;
  assert.ok(aim && near && far);
  const tick = (tap: number | null = null) => step2(world, { ...NEUTRAL, holdFire: true, tap });
  const expectTarget = (id: number) => assert.equal(aim.target, id);
  const expectTap = (id: number, hiddenTicks: number) => assert.deepEqual(soldier.tapped, { id, hiddenTicks });

  tick(far.id);
  expectTarget(near.id);
  assert.deepEqual(world.visible, [near.id]);
  tick(999);
  expectTarget(near.id);
  world.cover = [];
  tick();
  expectTarget(near.id);
  assert.deepEqual(world.visible, [near.id, far.id]);
  tick(far.id);
  expectTarget(far.id);
  expectTap(far.id, 0);

  world.cover = cover;
  for (let hidden = 1; hidden <= 30; hidden++) {
    tick(far.id);
    expectTarget(far.id);
    expectTap(far.id, hidden);
    assert.deepEqual(world.visible, [near.id]);
  }
  world.cover = [];
  tick(far.id);
  expectTarget(far.id);
  expectTap(far.id, 0);

  world.cover = cover;
  for (let hidden = 1; hidden < 60; hidden++) {
    tick(far.id);
    expectTarget(far.id);
    expectTap(far.id, hidden);
  }
  tick(far.id);
  expectTarget(near.id);
  assert.equal(soldier.tapped, null);
  assert.deepEqual(world.visible, [near.id]);

  world.cover = [];
  tick(far.id);
  expectTarget(near.id);
  assert.deepEqual(world.visible, [near.id, far.id]);
  tick();
  tick(far.id);
  expectTarget(far.id);

  const hp = far.hp;
  far.hp = 0;
  tick(far.id);
  expectTarget(near.id);
  assert.equal(soldier.tapped, null);
  far.hp = hp;
  tick();
  tick(far.id);
  expectTarget(far.id);
  far.surrendered = true;
  tick(far.id);
  expectTarget(near.id);
  assert.equal(soldier.tapped, null);
});
