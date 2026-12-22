import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2 } from '../../src/core2/step.ts';
import type { Input2 } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('step: events last one tick and death ends the run', () => {
  const idle: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const scenario = SCENARIOS.range();
  const living = createWorld2({ ...scenario, foes: [], objectives: [
    { k: 'reach', pos: scenario.soldier, r: 1 },
  ] }, 7);
  living.events.push({ type: 'stance', stance: 'stand' });
  step2(living, idle);
  assert.deepEqual(living.events, []);
  assert.equal(living.tick, 1);
  assert.equal(living.status, 'playing');

  for (const hp of [0, -1]) {
    const world = createWorld2(scenario, 7);
    world.soldier.hp = hp;
    world.events.push({ type: 'end', won: false });
    step2(world, idle);
    assert.equal(world.status, 'lost');
    assert.equal(world.tick, 1);
    assert.deepEqual(world.events, [{ type: 'lost' }]);

    const frozen = structuredClone(world);
    step2(world, { ...idle, mx: 1, sprint: true, stance: 'crouch' });
    assert.deepEqual(world, frozen);
  }
});
