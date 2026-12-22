import assert from 'node:assert/strict';
import { test } from 'node:test';
import { randomBot } from '../../src/core2/bot2.ts';
import { worldProblem } from '../../src/core2/run.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2 } from '../../src/core2/step.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('soak: an hour of random input never breaks the world', () => {
  const scenario = SCENARIOS.range();
  const seeds = new Set<number>();
  let seed = 0;
  let executed = 0;
  let scheduledChecks = 0;
  const nextRun = () => {
    seed += 1;
    const world = createWorld2(scenario, seed);
    seeds.add(world.seed);
    return { world, bot: randomBot(seed) };
  };

  for (let section = 0; section < 6; section++) {
    let run = nextRun();
    for (let tick = 0; tick < 18_000; tick++) {
      if (run.world.status !== 'playing') run = nextRun();
      const { world, bot } = run;
      const previousTick = world.tick;
      step2(world, bot(world));
      assert.equal(world.tick, previousTick + 1);
      executed += 1;

      const checkDue = executed % 30 === 0;
      if (checkDue || world.status !== 'playing') {
        assert.equal(worldProblem(world), null, `Seed ${world.seed}, run tick ${world.tick}, total ticks ${executed}`);
        if (checkDue) scheduledChecks += 1;
      }
    }
  }

  assert.equal(executed, 108_000);
  assert.equal(scheduledChecks, 3_600);
  assert.ok(seeds.size >= 6);
});
