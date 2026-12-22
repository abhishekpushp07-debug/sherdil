import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fingerprint2 } from '../../src/core2/fingerprint.ts';
import type { InputLog2 } from '../../src/core2/replay.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2, SYSTEMS } from '../../src/core2/step.ts';
import type { Input2, World2 } from '../../src/core2/types.ts';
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
