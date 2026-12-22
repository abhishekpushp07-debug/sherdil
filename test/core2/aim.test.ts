import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import { CROUCH_TICKS2 } from '../../src/core2/data/index.ts';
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
