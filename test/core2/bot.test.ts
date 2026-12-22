import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('bot: do-nothing returns a neutral input', async () => {
  const { NEUTRAL, idleBot, botByName } = await import('../../src/core2/bot2.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const before = structuredClone(world);
  const neutral = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const first = idleBot(world);
  const second = idleBot(world);

  assert.deepEqual(NEUTRAL, neutral);
  assert.deepEqual(first, neutral);
  assert.deepEqual(second, neutral);
  assert.notEqual(first, NEUTRAL);
  assert.notEqual(first, second);
  assert.ok(Object.isFrozen(NEUTRAL));

  Object.assign(first, { mx: 1, my: -1, sprint: true, stance: 'crouch', holdFire: true, tap: 5 });
  assert.deepEqual(second, neutral);
  assert.deepEqual(idleBot(world), neutral);
  assert.equal(botByName('idle'), idleBot);
  assert.deepEqual(botByName('main')?.(world), neutral);
  for (const name of ['', 'unknown', 'constructor', 'toString', '__proto__']) {
    assert.equal(botByName(name), null);
  }
  assert.deepEqual(world, before);
});
