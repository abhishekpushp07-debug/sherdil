import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2, SYSTEMS } from '../../src/core2/step.ts';
import type { Input2, World2 } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('order: ORDER.md lists the systems in step order', (t) => {
  const expected = [
    'input', 'stance', 'move', 'stamina', 'noise', 'senses', 'ai',
    'aim', 'fire', 'damage', 'items', 'objectives', 'end',
  ];
  const names = SYSTEMS.map(({ name }) => name);
  assert.deepEqual(names, expected);
  const doc = readFileSync(new URL('../../docs/v2/ORDER.md', import.meta.url), 'utf8');
  assert.deepEqual(doc.match(/^\d+\. `\w+`/gm), names.map((name, i) => `${i + 1}. \`${name}\``));

  const world = createWorld2(SCENARIOS.range(), 7);
  const input: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: true, tap: null };
  world.events.push({ type: 'stance', from: 'crouch', to: 'stand' });
  const tick = world.tick;
  const calls: string[] = [];
  for (const system of SYSTEMS) {
    const { name, run } = system;
    t.mock.method(system, 'run', (state: World2, controls: Input2) => {
      assert.equal(state, world);
      assert.equal(controls, input);
      assert.equal(state.tick, tick);
      if (!calls.length) assert.deepEqual(state.events, []);
      calls.push(name);
      run(state, controls);
    });
  }
  step2(world, input);
  assert.deepEqual(calls, expected);
  assert.equal(world.tick, tick + 1);

  for (const status of ['won', 'lost'] as const) {
    world.status = status;
    world.events = [{ type: 'end', won: status === 'won' }];
    const before = structuredClone(world);
    step2(world, input);
    assert.deepEqual(world, before);
    assert.deepEqual(calls, expected);
  }
});
