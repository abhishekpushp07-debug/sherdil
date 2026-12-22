import type { Bot2 } from './bot2.ts';
import { fingerprint2 } from './fingerprint.ts';
import type { Scenario2 } from './scenario.ts';
import { step2 } from './step.ts';
import { createWorld2 } from './world.ts';

export function runScenario(scenario: Scenario2, seed: number, bot: Bot2, maxTicks: number) {
  if (!Number.isSafeInteger(maxTicks) || maxTicks < 0) throw new Error('Invalid tick limit');

  const world = createWorld2(scenario, seed);
  for (let tick = 0; tick < maxTicks && world.status === 'playing'; tick++) {
    step2(world, bot(world));
  }
  return { status: world.status, ticks: world.tick, fingerprint: fingerprint2(world), world };
}
