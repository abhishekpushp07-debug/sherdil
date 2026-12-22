import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import { range } from '../../src/core2/scenarios/range.ts';
import { step2 } from '../../src/core2/step.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('fire: busy hands cannot fire', async () => {
  const { canFire } = await import('../../src/core2/fire.ts');
  const scenario = range();
  const world = createWorld2(scenario, 7);
  const { soldier } = world;
  const other = createWorld2(scenario, 7).soldier;
  const defaultGun = { id: 'insas', mode: 'burst', bloom: 0, cooldown: 0 };
  const defaultAim = { target: null, settle: 0 };
  assert.deepEqual(soldier.gun, defaultGun);
  assert.deepEqual(soldier.aim, defaultAim);
  assert.notEqual(soldier.gun, other.gun);
  assert.notEqual(soldier.aim, other.aim);
  assert.equal(canFire(soldier), true);

  step2(world, { ...NEUTRAL, mx: 1, sprint: true });
  assert.equal(soldier.gait, 'sprint');
  assert.equal(canFire(soldier), false);
  step2(world, NEUTRAL);
  assert.equal(soldier.gait, 'still');
  assert.equal(canFire(soldier), true);
  step2(world, { ...NEUTRAL, stance: 'crouch' });
  assert.equal(soldier.gait, 'still');
  assert.equal(soldier.change?.to, 'crouch');
  assert.equal(canFire(soldier), false);
  step2(world, { ...NEUTRAL, stance: 'stand' });
  assert.equal(soldier.change, null);
  assert.equal(canFire(soldier), true);

  for (const action of ['roll', 'climb', 'none'] as const) {
    soldier.action = action;
    assert.equal(canFire(soldier), action === 'none', action);
  }

  assert.ok(soldier.gun && soldier.aim);
  soldier.gun.bloom = 0.25;
  soldier.aim.settle = 1;
  assert.deepEqual(other.gun, defaultGun);
  assert.deepEqual(other.aim, defaultAim);
  soldier.gun = null;
  assert.equal(canFire(soldier), false);
  delete soldier.gun;
  assert.equal(canFire(soldier), false);
});
