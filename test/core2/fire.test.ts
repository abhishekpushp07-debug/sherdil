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

test('fire: bloom grows while firing and recovers after', async () => {
  const { shoot, recover } = await import('../../src/core2/fire.ts');
  const base = createWorld2(range(), 7).soldier.gun!;
  const ak = { ...base, id: 'ak' as const, cooldown: 2 };
  const close = (actual: number, expected: number) => assert.ok(Math.abs(actual - expected) < 1e-12);
  for (let tick = 0; tick <= 27; tick++) {
    if (tick > 0) recover(ak);
    if (tick % 3 === 0) shoot(ak);
    close(ak.bloom, (1 + Math.floor(tick / 3)) * 0.045);
  }
  close(ak.bloom, 0.45);
  for (let idle = 1; idle <= 30; idle++) {
    recover(ak);
    close(ak.bloom, Math.max(0, 0.45 - Math.max(0, idle - 4) * 0.03));
  }
  assert.equal(ak.bloom, 0);
  assert.equal(ak.cooldown, 2);

  for (let i = 0; i < 20; i++) shoot(ak);
  assert.equal(ak.bloom, 0.6);
  for (let i = 0; i < 4; i++) recover(ak);
  shoot(ak); // A shot at the cap still restarts the delay.
  for (let i = 0; i < 4; i++) recover(ak);
  assert.equal(ak.bloom, 0.6);
  recover(ak);
  close(ak.bloom, 0.57);

  const pistol = { ...base, id: 'pistol' as const };
  shoot(pistol);
  for (let i = 0; i < 8; i++) recover(pistol);
  assert.equal(pistol.bloom, 0.05);
  recover(pistol);
  close(pistol.bloom, 0.01);
  recover(pistol);
  assert.equal(pistol.bloom, 0);

  for (const id of ['khukri', 'ubgl', 'rocket'] as const) {
    const gun = { ...base, id };
    shoot(gun);
    recover(gun);
    assert.deepEqual(gun, { ...base, id });
  }
});

test('fire: settle delays the first shot', async () => {
  const { ready, updateSettle } = await import('../../src/core2/fire.ts');
  const world = createWorld2(range(), 7);
  const { soldier } = world;
  const { aim } = soldier;
  const [first, second] = world.foes;
  assert.ok(aim && first && second);

  const tick = (expected: boolean) => {
    updateSettle(world);
    const remaining = aim.settle;
    assert.equal(ready(world), expected);
    assert.equal(ready(world), expected);
    assert.equal(aim.settle, remaining);
    updateSettle(world);
    assert.equal(aim.settle, remaining);
    step2(world, NEUTRAL);
  };
  const expectReadyAfter = (steps: number) => {
    assert.equal(ready(world), false);
    for (let step = 1; step <= steps; step++) tick(step === steps);
    assert.equal(ready(world), true);
  };

  assert.equal(ready(world), false);
  aim.target = first.id;
  expectReadyAfter(11);
  aim.target = second.id;
  tick(false);
  tick(false);
  aim.target = first.id;
  expectReadyAfter(11);

  aim.target = null;
  tick(false);
  assert.equal(aim.settle, 0);
  aim.target = first.id;
  expectReadyAfter(11);

  soldier.gun = { id: 'pistol', mode: 'single', bloom: 0, cooldown: 0 };
  expectReadyAfter(6);

  soldier.action = 'roll';
  tick(false);
  tick(false);
  assert.equal(aim.settle, 6);
  soldier.action = 'none';
  expectReadyAfter(6);

  soldier.gun = null;
  tick(false);
  assert.equal(aim.settle, 0);
  soldier.gun = { id: 'pistol', mode: 'single', bloom: 0, cooldown: 0 };
  expectReadyAfter(6);
});
