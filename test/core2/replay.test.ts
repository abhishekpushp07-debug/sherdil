import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import { fingerprint2 } from '../../src/core2/fingerprint.ts';
import type { InputLog2 } from '../../src/core2/replay.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2, SYSTEMS } from '../../src/core2/step.ts';
import type { Input2, Soldier, World2 } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('replay: a log replays to the same fingerprint', async (t) => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const seed = 7;
  const world = createWorld2(scenario, seed);
  const [foe] = world.foes;
  assert.ok(foe);
  const idle: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const east: Input2 = { ...idle, mx: 0.5 };
  const tap: Input2 = { ...east, tap: foe.id };
  const crouch: Input2 = { ...tap, stance: 'crouch' };
  const sprint: Input2 = { ...crouch, sprint: true };
  const hold: Input2 = { ...sprint, holdFire: true };
  const north: Input2 = { ...hold, mx: 0, my: -0.75 };
  const releaseTap: Input2 = { ...north, tap: null };
  const entries: InputLog2['entries'] = [
    [25, east], [75, tap], [125, crouch], [175, sprint],
    [225, hold], [275, north], [450, releaseTap], [525, idle],
  ];
  let log: InputLog2 = { v: 1, scenario: scenario.id, seed, end: 0, entries: [] };
  const controls = { ...idle };
  const expected: Input2[] = [];
  let cursor = 0;
  for (let tick = 0; tick < 600; tick++) {
    const entry = entries[cursor];
    if (entry?.[0] === tick) {
      Object.assign(controls, entry[1]);
      cursor++;
    }
    if (tick === 300) log = JSON.parse(JSON.stringify(log));
    expected.push({ ...controls });
    const input = tick === 10 ? { ...controls, mx: NaN, my: Infinity } : controls;
    record2(log, world, input);
    step2(world, input);
  }
  controls.mx = 1;
  controls.tap = foe.id;
  assert.deepEqual(log, { v: 1, scenario: scenario.id, seed, end: 600, entries });

  const applied: Input2[] = [];
  const move = SYSTEMS.find(({ name }) => name === 'move');
  assert.ok(move);
  const { run } = move;
  t.mock.method(move, 'run', (state: World2, input: Input2) => {
    applied.push({ ...input });
    return run(state, input);
  });
  const roundTrip: InputLog2 = JSON.parse(JSON.stringify(log));
  const replayed = playLog2(roundTrip, scenario);
  assert.equal(replayed.tick, 600);
  assert.deepEqual(applied, expected);
  assert.deepEqual(replayed, world);
  assert.equal(fingerprint2(replayed), fingerprint2(world));
  assert.deepEqual(roundTrip, log);
  assert.throws(() => playLog2(log, { ...scenario, id: 'different' }), /scenario/i);
  assert.throws(() => playLog2({ ...log, end: Infinity }, scenario), /end tick/i);

  const damage = SYSTEMS.find(({ name }) => name === 'damage');
  assert.ok(damage);
  t.mock.method(damage, 'run', (state: World2) => { state.soldier.hp = 0; });
  const terminal = playLog2(log, scenario);
  assert.equal(terminal.tick, 1);
  assert.equal(terminal.status, 'lost');
});

test('replay: sprint and stance replay the same', async () => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const seed = 7;
  const world = createWorld2(scenario, seed);
  const [foe] = world.foes;
  assert.ok(foe);

  const changes: [number, Partial<Input2>][] = [
    [0, { mx: 1 }], [6, { mx: 0 }], [10, { mx: 1 }], [14, { mx: 0.5 }],
    [16, { sprint: true }], [18, { mx: 0.8 }], [22, { stance: 'crouch' }], [23, { stance: null }],
    [30, { holdFire: true }], [31, { tap: foe.id }], [32, { my: -0.5 }],
    [33, { stance: 'prone' }], [34, { stance: null }], [55, { stance: 'stand' }], [56, { stance: null }],
  ];
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed, end: 0, entries: [] };
  const expected: InputLog2['entries'] = [];
  const input = { ...NEUTRAL };
  let cursor = 0;
  for (let tick = 0; tick < 60; tick++) {
    const change = changes[cursor];
    if (change?.[0] === tick) {
      Object.assign(input, change[1]);
      expected.push([tick, { ...input }]);
      cursor++;
    }
    record2(log, world, input);
    step2(world, input);
    if (tick === 10 || tick === 18) {
      assert.equal(world.soldier.gait, 'sprint');
      assert.ok((world.soldier.stamina ?? Infinity) < 100);
    }
    if (tick === 29) assert.equal(world.soldier.stance, 'crouch');
    if (tick === 50) assert.equal(world.soldier.stance, 'prone');
  }
  assert.equal(world.tick, 60);
  assert.equal(log.end, 60);
  assert.deepEqual(log.entries, expected);
  assert.equal(log.entries.length, changes.length);
  assert.deepEqual(world.soldier.change, { to: 'stand', ticksLeft: 13 });
  assert.ok((world.soldier.stepDistance ?? 0) > 0);

  const replay = playLog2(JSON.parse(JSON.stringify(log)), scenario);
  assert.deepEqual(replay, world);
  const original = fingerprint2(world);
  assert.equal(fingerprint2(replay), original);
  const mutations: Partial<Soldier>[] = [
    { stamina: 75 }, { lockTicks: 1 }, { gait: 'still' }, { stance: 'crouch' },
    { change: null }, { change: { to: 'crouch', ticksLeft: 13 } }, { change: { to: 'stand', ticksLeft: 12 } },
    { lastFullTick: world.tick }, { tapArmed: true }, { stepDistance: 0 }, { tiredPending: true },
    { action: 'climb' }, { load: 0.81 }, { heavy: true },
  ];
  for (const mutation of mutations) {
    assert.notEqual(fingerprint2({ ...world, soldier: { ...world.soldier, ...mutation } }), original,
      JSON.stringify(mutation));
  }
  const reordered = { ...world, soldier: { ...world.soldier, change: { ticksLeft: 13, to: 'stand' as const } } };
  assert.equal(fingerprint2(reordered), original);
});

test('replay: mode-only changes keep sparse snapshots', async (t) => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const world = createWorld2(scenario, 7);
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  const auto: Input2 = { ...NEUTRAL, mode: 'auto' };
  const east: Input2 = { ...NEUTRAL, mx: 0.5 };
  const inputs: Input2[] = [
    NEUTRAL, { ...NEUTRAL, mode: null }, auto, auto, { ...NEUTRAL, mode: 'single' },
    { ...NEUTRAL, mode: null }, NEUTRAL, east,
  ];
  for (const input of inputs) {
    record2(log, world, input);
    step2(world, input);
  }
  auto.mode = 'burst';
  assert.equal(Object.hasOwn(NEUTRAL, 'mode'), false);
  assert.equal(log.end, inputs.length);
  assert.deepEqual(log.entries, [
    [2, { ...NEUTRAL, mode: 'auto' }],
    [4, { ...NEUTRAL, mode: 'single' }],
    [5, NEUTRAL],
    [7, east],
  ]);

  const applied: Input2['mode'][] = [];
  const move = SYSTEMS.find(({ name }) => name === 'move');
  assert.ok(move);
  const { run } = move;
  t.mock.method(move, 'run', (state: World2, input: Input2) => {
    applied.push(input.mode);
    return run(state, input);
  });

  const roundTrip: InputLog2 = JSON.parse(JSON.stringify(log));
  assert.deepEqual(playLog2(roundTrip, scenario), world);
  assert.deepEqual(applied, [undefined, undefined, 'auto', 'auto', 'single', undefined, undefined, undefined]);
});
