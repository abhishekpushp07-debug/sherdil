import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import type { InputLog2 } from '../../src/core2/replay.ts';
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
    world.tick += 1;
  };
  const expectReadyAfter = (steps: number) => {
    assert.equal(ready(world), false);
    const startTick = world.tick;
    for (let step = 1; step <= steps; step++) tick(step === steps);
    assert.equal(ready(world), true);
    assert.equal(world.tick - startTick, steps);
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

test('fire: modes differ in rounds and bloom', async () => {
  const { cadence } = await import('../../src/core2/fire.ts');
  const { WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const base = createWorld2(range(), 7).soldier.gun!;
  type Gun = typeof base;
  function run(gun: Gun, ticks: number) {
    const fired: number[] = [];
    for (let tick = 0; tick < ticks; tick++) {
      const count = cadence(gun, true);
      for (let i = 0; i < count; i++) fired.push(tick);
    }
    assert.equal(gun.shotsFired, fired.length);
    return fired;
  }

  const single: Gun = { ...base, id: 'ak', mode: 'single' };
  const burst: Gun = { ...base, id: 'ak', mode: 'burst' };
  const auto: Gun = { ...base, id: 'ak', mode: 'auto' };
  assert.deepEqual(run(single, 90), [0, 12, 24, 36, 48, 60, 72, 84]);
  assert.deepEqual(run(burst, 90), [0, 3, 6, 18, 21, 24, 36, 39, 42, 54, 57, 60, 72, 75, 78]);
  assert.deepEqual(run(auto, 90), Array.from({ length: 30 }, (_, i) => 3 * i));
  // The last burst ends six ticks earlier than the last single shot.
  assert.ok(Math.abs(single.bloom - 0.015) < 1e-12);
  assert.equal(burst.bloom, 0);
  assert.equal(auto.bloom, 0.6);

  for (const id of ['lmg', 'smg'] as const) {
    const ticks = run({ ...base, id, mode: 'auto' }, 1800);
    const { rpm } = WEAPONS2[id];
    assert.equal(ticks.length, rpm);
    for (const [n, tick] of ticks.entries()) assert.equal(tick, Math.floor(n * 1800 / rpm));
  }

  const paused: Gun = { ...base, id: 'ak', mode: 'auto' };
  assert.equal(cadence(paused, true), 1);
  assert.equal(cadence(paused, false), 0);
  assert.equal(cadence(paused, true), 0); // Releasing cannot shorten the interval.
  assert.equal(cadence(paused, true), 1);
  for (let i = 0; i < 4; i++) cadence(paused, false);
  assert.equal(paused.bloom, 0.09);
  cadence(paused, false);
  assert.equal(paused.bloom, 0.06);
  for (let i = 0; i < 120; i++) cadence(paused, false);
  assert.equal(paused.cooldown, 0);
  assert.equal(cadence(paused, true), 1);
  assert.equal(paused.shotsFired, 3);

  const overdue: Gun = { ...base, id: 'smg', mode: 'auto', cooldown: -0.05 };
  assert.equal(cadence(overdue, true), 2);
  assert.equal(overdue.shotsFired, 2);
  assert.ok(Math.abs(overdue.bloom - 0.07) < 1e-12);
  for (const id of ['khukri', 'ubgl', 'rocket'] as const) {
    const gun: Gun = { ...base, id, mode: 'single' };
    assert.equal(cadence(gun, true), 0);
    assert.equal(gun.cooldown, 0);
    assert.equal(gun.bloom, 0);
  }
});

test('fire: the mode changes only to a listed one', async () => {
  const { setFireMode } = await import('../../src/core2/fire.ts');
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = range();
  const world = createWorld2(scenario, 7);
  const { soldier } = world;
  const safe = { ...NEUTRAL, holdFire: true };
  const auto = { ...safe, mode: 'auto' } as const;
  const single = { ...safe, mode: 'single' } as const;
  const burst = { ...safe, mode: 'burst' } as const;
  const neutral = { ...safe, mode: null };

  const insas = soldier.gun;
  assert.ok(insas);
  insas.burstShots = 2;
  insas.cooldown = 0.2;
  const before = { ...insas };
  for (const input of [auto, neutral, safe, burst]) {
    setFireMode(world, input);
    assert.deepEqual(insas, before);
  }

  const ak = { ...insas, id: 'ak' as const };
  soldier.gun = ak;
  step2(world, auto);
  assert.equal(soldier.gun.mode, 'auto');
  assert.equal(soldier.gun.cooldown, 0);
  assert.equal(soldier.gun.burstShots, 0);
  soldier.gun.cooldown = 0.3;
  step2(world, single);
  assert.equal(soldier.gun.mode, 'single');
  assert.equal(soldier.gun.cooldown, 0);
  step2(world, burst);
  assert.equal(soldier.gun.mode, 'burst');
  assert.equal(soldier.gun.shotsFired ?? 0, 0);

  soldier.gun = null;
  step2(world, auto);
  assert.equal(soldier.gun, null);

  const recorded = createWorld2(scenario, 7);
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  for (const [input, mode] of [
    [auto, 'burst'], [single, 'single'], [single, 'single'], [neutral, 'single'], [burst, 'burst'],
  ] as const) {
    record2(log, recorded, input);
    step2(recorded, input);
    assert.equal(recorded.soldier.gun?.mode, mode);
  }
  assert.equal(recorded.soldier.gun?.shotsFired ?? 0, 0);
  assert.deepEqual(log.entries, [[0, auto], [1, single], [3, safe], [4, burst]]);
  assert.deepEqual(playLog2(JSON.parse(JSON.stringify(log)), scenario), recorded);
});
