import assert from 'node:assert/strict';
import { test } from 'node:test';
import { idleBot } from '../../src/core2/bot2.ts';
import { fingerprint2 } from '../../src/core2/fingerprint.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('run: stops at the tick limit or a lost run', async () => {
  const { runScenario } = await import('../../src/core2/run.ts');
  const scenario = SCENARIOS.range();
  const seed = 7;
  const inputsAt: number[] = [];
  const limited = runScenario(scenario, seed, (world) => {
    inputsAt.push(world.tick);
    return idleBot(world);
  }, 90);
  assert.equal(limited.status, 'playing');
  assert.equal(limited.ticks, 90);
  assert.equal(limited.world.tick, 90);
  assert.equal(limited.world.seed, seed);
  assert.equal(limited.fingerprint, fingerprint2(limited.world));
  assert.deepEqual(inputsAt, Array.from({ length: 90 }, (_, tick) => tick));

  let lossCalls = 0;
  const lost = runScenario(scenario, seed, (world) => {
    lossCalls++;
    assert.equal(world.tick, 0);
    world.soldier.hp = 0;
    return idleBot(world);
  }, 90);
  assert.equal(lossCalls, 1);
  assert.equal(lost.status, 'lost');
  assert.equal(lost.ticks, 1);
  assert.equal(lost.world.status, 'lost');
  assert.equal(lost.world.tick, 1);
  assert.deepEqual(lost.world.events, [{ type: 'lost' }]);
  assert.equal(lost.fingerprint, fingerprint2(lost.world));

  const initial = createWorld2(scenario, seed);
  const empty = runScenario(scenario, seed, () => assert.fail('A zero budget must not call the bot'), 0);
  assert.equal(empty.status, 'playing');
  assert.equal(empty.ticks, 0);
  assert.deepEqual(empty.world, initial);
  assert.equal(empty.fingerprint, fingerprint2(initial));

  for (const limit of [-1, 1.5, NaN, Infinity, Number.MAX_SAFE_INTEGER + 1]) {
    assert.throws(() => runScenario(scenario, seed, idleBot, limit), /tick limit/i);
  }
});
