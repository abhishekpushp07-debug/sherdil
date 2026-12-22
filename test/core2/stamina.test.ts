import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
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

test('stamina: rolling and climbing spend it', async () => {
  const { canRoll, spendRoll } = await import('../../src/core2/stamina.ts');
  const { CLIMB_COST2 } = await import('../../src/core2/data/index.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const { soldier } = world;
  const sprint = { ...NEUTRAL, mx: 1, sprint: true };

  assert.equal(canRoll(soldier), true);
  assert.equal(spendRoll(soldier), true);
  assert.equal(soldier.stamina, 65);
  soldier.action = 'roll';
  step2(world, NEUTRAL);
  step2(world, sprint);
  assert.equal(soldier.stamina, 65);
  soldier.action = 'none';

  soldier.stamina = 34.99;
  assert.equal(canRoll(soldier), false);
  assert.equal(spendRoll(soldier), false);
  assert.equal(soldier.stamina, 34.99);
  soldier.stamina = 35;
  soldier.lockTicks = 1;
  assert.equal(canRoll(soldier), false);
  assert.equal(spendRoll(soldier), false);
  assert.equal(soldier.stamina, 35);
  soldier.lockTicks = 0;
  assert.equal(canRoll(soldier), true);
  assert.equal(spendRoll(soldier), true);
  assert.equal(soldier.stamina, 0);
  assert.equal(spendRoll(soldier), false);
  assert.equal(soldier.stamina, 0);

  const climbing = createWorld2(SCENARIOS.range(), 7);
  climbing.soldier.action = 'climb';
  for (let tick = 1; tick <= 30; tick++) {
    step2(climbing, tick <= 15 ? NEUTRAL : sprint);
    assert.ok(Math.abs((climbing.soldier.stamina ?? NaN) - (100 - tick * 6 / 30)) < 1e-10);
  }
  assert.equal(climbing.tick, 30);
  assert.ok(Math.abs((climbing.soldier.stamina ?? NaN) - 94) < 1e-10);
  climbing.soldier.stamina = 0.1;
  step2(climbing, NEUTRAL);
  assert.equal(climbing.soldier.stamina, 0);

  const { gear }: { gear: { id: string; effect: string }[] } = JSON.parse(
    readFileSync(new URL('../../design2/gear.json', import.meta.url), 'utf8'),
  );
  assert.ok(gear.find(({ id }) => id === 'rope')?.effect.includes(`${CLIMB_COST2} stamina a second while climbing`));
});

test('stamina: empty means no sprint for 1.5 s', async () => {
  const { canRoll, spendRoll } = await import('../../src/core2/stamina.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const { soldier } = world;
  const push = { ...NEUTRAL, mx: 1 };
  const sprint = { ...push, sprint: true };
  soldier.stamina = 0.1;
  step2(world, sprint);
  assert.equal(soldier.gait, 'sprint');
  assert.equal(soldier.stamina, 0);
  assert.equal(soldier.lockTicks, 45);

  for (let tick = 1; tick <= 45; tick++) {
    assert.equal(canRoll(soldier), false);
    step2(world, sprint);
    assert.equal(soldier.gait, 'run');
    assert.equal(soldier.lockTicks, 45 - tick);
    assert.ok(Math.abs((soldier.stamina ?? NaN) - tick * 14 / 30) < 1e-10);
  }
  assert.equal(world.tick, 46);
  assert.equal(canRoll(soldier), false);
  step2(world, sprint);
  assert.equal(soldier.gait, 'sprint');
  assert.equal(soldier.lockTicks, 0);
  assert.ok(Math.abs((soldier.stamina ?? NaN) - (21 - 12 / 30)) < 1e-10);

  soldier.stamina = 35;
  assert.equal(canRoll(soldier), true);
  assert.equal(spendRoll(soldier), true);
  assert.equal(soldier.stamina, 0);
  assert.equal(soldier.lockTicks, 45);
  soldier.action = 'roll';
  step2(world, NEUTRAL);
  assert.equal(soldier.lockTicks, 44);
  assert.equal(soldier.stamina, 0);

  const gesture = createWorld2(SCENARIOS.range(), 7);
  gesture.soldier.stamina = 0.1;
  step2(gesture, sprint);
  step2(gesture, NEUTRAL);
  assert.equal(gesture.soldier.tapArmed, false);
  step2(gesture, push);
  assert.equal(gesture.soldier.gait, 'run');
  for (let tick = 0; tick < 43; tick++) step2(gesture, push);
  step2(gesture, push);
  assert.equal(gesture.soldier.gait, 'run');
  step2(gesture, NEUTRAL);
  step2(gesture, push);
  assert.equal(gesture.soldier.gait, 'sprint');

  const climb = createWorld2(SCENARIOS.range(), 7);
  climb.soldier.action = 'climb';
  climb.soldier.stamina = 0.1;
  step2(climb, NEUTRAL);
  assert.equal(climb.soldier.lockTicks, 45);
  for (let tick = 1; tick <= 46; tick++) {
    step2(climb, NEUTRAL);
    assert.equal(climb.soldier.lockTicks, Math.max(0, 45 - tick));
    assert.equal(climb.soldier.stamina, 0);
  }
  climb.soldier.action = 'none';
  step2(climb, sprint);
  assert.equal(climb.soldier.gait, 'run');
  step2(climb, sprint);
  assert.equal(climb.soldier.gait, 'sprint');
});

test('stamina: heavy weapon and overload cost more', async () => {
  const { canRoll, spendRoll } = await import('../../src/core2/stamina.ts');
  const still = { ...NEUTRAL, holdFire: true };
  const sprint = { ...still, mx: 1, sprint: true };
  const cases = [
    { rounds: 0, loadout: {}, sprintCost: 12, climbCost: 6, rollCost: 35 },
    { rounds: 120, loadout: { heavy: false }, sprintCost: 12, climbCost: 6, rollCost: 35 },
    { rounds: 122, loadout: {}, sprintCost: 15, climbCost: 7.5, rollCost: 43.75 },
    { rounds: 0, loadout: { heavy: true }, sprintCost: 15, climbCost: 7.5, rollCost: 43.75 },
    { rounds: 122, loadout: { heavy: true }, sprintCost: 18.75, climbCost: 9.375, rollCost: 54.6875 },
  ];

  for (const { rounds, loadout, sprintCost, climbCost, rollCost } of cases) {
    const world = createWorld2(SCENARIOS.range(), 7);
    const { soldier } = world;
    Object.assign(soldier, loadout);
    soldier.ammo = { '9mm': 0, '5.56': rounds, '7.62': 0, '12b': 0, '.338': 0, '40mm': 0, '84mm': 0 };
    step2(world, still);
    assert.equal(soldier.load, (rounds * 0.5) / 75);
    assert.equal(spendRoll(soldier), true);
    assert.equal(soldier.stamina, 100 - rollCost);
    assert.equal(soldier.lockTicks, 0);
    soldier.stamina = 100;

    for (let tick = 0; tick < 30; tick++) step2(world, sprint);
    assert.ok(Math.abs((soldier.stamina ?? NaN) - (100 - sprintCost)) < 1e-10);
    for (let tick = 0; tick < 30; tick++) step2(world, still);
    assert.ok(Math.abs((soldier.stamina ?? NaN) - Math.min(100, 100 - sprintCost + 14)) < 1e-10);

    soldier.stamina = 100;
    soldier.action = 'climb';
    for (let tick = 0; tick < 30; tick++) step2(world, still);
    assert.ok(Math.abs((soldier.stamina ?? NaN) - (100 - climbCost)) < 1e-10);
    soldier.action = 'none';

    soldier.stamina = rollCost - 0.01;
    const before = structuredClone(soldier);
    assert.equal(canRoll(soldier), false);
    assert.equal(spendRoll(soldier), false);
    assert.deepEqual(soldier, before);
    soldier.stamina = 100;
    assert.equal(spendRoll(soldier), true);
    assert.equal(soldier.stamina, 100 - rollCost);
    soldier.stamina = rollCost;
    assert.equal(canRoll(soldier), true);
    assert.equal(spendRoll(soldier), true);
    assert.equal(soldier.stamina, 0);
    assert.equal(soldier.lockTicks, 45);
  }
});

test('stamina: swapping keeps movement costs', () => {
  const scenario = { ...SCENARIOS.range(), cover: [], foes: [] };
  const still = { ...NEUTRAL, holdFire: true };
  const cases = [
    { input: { ...still, mx: 1, sprint: true }, gait: 'sprint', rate: -12 },
    { input: { ...still, mx: 0.4 }, gait: 'walk', rate: 14 },
    { input: still, gait: 'still', rate: 14 },
  ] as const;

  for (const { input, gait, rate } of cases) {
    const swap = createWorld2(scenario, 7);
    const control = createWorld2(scenario, 7);
    swap.soldier.stamina = 50;
    control.soldier.stamina = 50;
    const request = { ...input, swap: 'side' } as const;

    for (let tick = 1; tick <= 12; tick++) {
      step2(swap, request);
      step2(control, input);
      assert.equal(typeof swap.soldier.action === 'object', tick < 12);
      assert.equal(swap.soldier.gait, gait);
      assert.equal(control.soldier.gait, gait);
      assert.deepEqual(swap.soldier.pos, control.soldier.pos);
      assert.equal(swap.soldier.stamina, control.soldier.stamina, `${gait} at tick ${tick}`);
      assert.ok(Math.abs((swap.soldier.stamina ?? NaN) - (50 + tick * rate / 30)) < 1e-10);
    }
    assert.equal(swap.soldier.hand, 'side');
    assert.equal(control.soldier.hand, 'long0');
  }
});

test('stamina: reloading keeps movement costs', () => {
  const scenario = { ...SCENARIOS.range(), cover: [], foes: [] };
  const still = { ...NEUTRAL, holdFire: true };
  const cases = [
    { input: { ...still, mx: 1, sprint: true }, gait: 'sprint', rate: -12, ticks: 1 },
    { input: { ...still, mx: 0.4 }, gait: 'walk', rate: 14, ticks: 12 },
    { input: still, gait: 'still', rate: 14, ticks: 12 },
  ] as const;

  for (const { input, gait, rate, ticks } of cases) {
    const reload = createWorld2(scenario, 7);
    const control = createWorld2(scenario, 7);
    const gun = reload.soldier.gun;
    const controlGun = control.soldier.gun;
    assert.ok(gun && controlGun);
    gun.mag = 8;
    controlGun.mag = 8;
    reload.soldier.stamina = 50;
    control.soldier.stamina = 50;

    step2(reload, { ...still, reload: true });
    step2(control, still);
    assert.deepEqual(reload.events, [{ type: 'reload_start', weapon: 'insas' }]);
    assert.equal(reload.soldier.stamina, control.soldier.stamina);
    const starting = control.soldier.stamina;
    assert.ok(starting !== undefined);

    for (let tick = 1; tick <= ticks; tick++) {
      const { action } = reload.soldier;
      assert.equal(typeof action === 'object' && action.k === 'reload', true);
      assert.equal(control.soldier.action ?? 'none', 'none');
      step2(reload, input);
      step2(control, input);
      assert.equal(reload.soldier.gait, gait);
      assert.equal(control.soldier.gait, gait);
      assert.deepEqual(reload.soldier.pos, control.soldier.pos);
      assert.equal(reload.soldier.stamina, control.soldier.stamina, `${gait} at tick ${tick}`);
      assert.ok(Math.abs((reload.soldier.stamina ?? NaN) - (starting + tick * rate / 30)) < 1e-10);
      assert.equal(gun.mag, 8);
    }
  }
});
