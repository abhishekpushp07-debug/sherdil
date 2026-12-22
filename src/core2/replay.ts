import type { Scenario2 } from './scenario.ts';
import { step2 } from './step.ts';
import type { Input2, World2 } from './types.ts';
import { createWorld2 } from './world.ts';

export type InputLog2 = {
  readonly v: 1;
  readonly scenario: string;
  readonly seed: number;
  end: number;
  readonly entries: [tick: number, input: Input2][];
};

const idle: Readonly<Required<Input2>> = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
const inputFields = Object.keys(idle) as (keyof Input2)[];

/** Record immediately before stepping. End is the first tick outside the recording. */
export function record2(log: InputLog2, world: World2, input: Input2): void {
  if (world.status !== 'playing') return;
  if (log.scenario !== world.scenarioId || log.seed !== world.seed) throw new Error('Replay log does not match the world');
  if (log.end !== world.tick) throw new Error('Replay recording requires consecutive ticks');

  const previous = log.entries.at(-1)?.[1] ?? idle;
  const sample: Input2 = {
    ...input,
    mx: Number.isFinite(input.mx) ? input.mx : 0,
    my: Number.isFinite(input.my) ? input.my : 0,
    tap: Number.isFinite(input.tap) ? input.tap : null,
  };
  if (inputFields.some((field) => previous[field] !== sample[field])) log.entries.push([world.tick, sample]);
  log.end = world.tick + 1;
}

export function playLog2(log: InputLog2, scenario: Scenario2): World2 {
  if (log.scenario !== scenario.id) throw new Error(`Replay scenario ${log.scenario} does not match ${scenario.id}`);
  if (log.v !== 1) throw new Error('Unsupported replay log version');
  if (!Number.isSafeInteger(log.end) || log.end < 0) throw new Error('Invalid replay end tick');

  const world = createWorld2(scenario, log.seed);
  let cursor = 0;
  let input: Input2 = idle;
  for (let tick = 0; tick < log.end && world.status === 'playing'; tick++) {
    const entry = log.entries[cursor];
    if (entry?.[0] === tick) {
      input = entry[1];
      cursor++;
    }
    step2(world, input);
  }
  return world;
}
