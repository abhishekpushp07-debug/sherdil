import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import type { Input2 } from '../../src/core2/types.ts';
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

test('bot: a script holds input until the next entry', async () => {
  const { scriptBot } = await import('../../src/core2/bot2.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const neutral: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const east = { mx: 1, holdFire: true };
  const south = { my: 1 };
  const entries: [number, Partial<Input2>][] = [[30, { my: -1 }], [0, east], [30, south]];
  const before = structuredClone(entries);
  const bot = scriptBot(entries);
  assert.deepEqual(entries, before);
  entries.length = 0;
  east.mx = -1;
  south.my = -1;

  assert.deepEqual(bot(world), { ...neutral, mx: 1, holdFire: true });
  world.tick = 29;
  assert.deepEqual(bot(world), { ...neutral, mx: 1, holdFire: true });
  world.tick = 30;
  const first = bot(world);
  assert.deepEqual(first, { ...neutral, my: 1 });
  first.my = -1;
  assert.deepEqual(bot(world), { ...neutral, my: 1 });
  world.tick = 120;
  assert.deepEqual(bot(world), { ...neutral, my: 1 });
  world.tick = 29;
  assert.deepEqual(bot(world), { ...neutral, mx: 1, holdFire: true });

  const idle = scriptBot([]);
  assert.deepEqual(idle(world), neutral);
  assert.notEqual(idle(world), idle(world));
  const late = scriptBot([[30, { mx: -1 }]]);
  assert.deepEqual(late(world), neutral);
  world.tick = 30;
  assert.deepEqual(late(world), { ...neutral, mx: -1 });
  world.tick = 7;
  assert.deepEqual(late(world), neutral);
});
