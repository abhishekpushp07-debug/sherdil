import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2 } from '../../src/core2/step.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('stamina: sprint drains and rest refills', () => {
  const world = createWorld2(SCENARIOS.range(), 7);
  const { soldier } = world;
  assert.equal(soldier.stamina, 100);
  assert.equal(soldier.lockTicks, 0);

  const sprint = { ...NEUTRAL, mx: 1, sprint: true };
  for (let i = 1; i <= 30; i++) {
    step2(world, sprint);
    assert.equal(soldier.gait, 'sprint');
    assert.ok(Math.abs(soldier.stamina - (100 - i * 12 / 30)) < 1e-10);
  }
  assert.ok(Math.abs(soldier.stamina - 88) < 0.01);

  // The stick eases to a walk even though the button stays down.
  for (let i = 1; i <= 15; i++) {
    step2(world, { ...sprint, mx: 0.4 });
    assert.equal(soldier.gait, 'walk');
    assert.ok(Math.abs(soldier.stamina - (88 + i * 14 / 30)) < 1e-10);
  }
  assert.ok(Math.abs(soldier.stamina - 95) < 0.01);

  for (let i = 1; i <= 15; i++) {
    step2(world, NEUTRAL);
    assert.equal(soldier.gait, 'still');
    assert.ok(Math.abs(soldier.stamina - Math.min(100, 95 + i * 14 / 30)) < 1e-10);
  }
  assert.equal(soldier.stamina, 100);
  assert.equal(soldier.lockTicks, 0);

  soldier.stamina = 0.1;
  step2(world, sprint);
  assert.equal(soldier.stamina, 0);
});
