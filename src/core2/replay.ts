import { NEUTRAL } from './bot2.ts';
import type { Scenario2 } from './scenario.ts';
import { step2 } from './step.ts';
import type { Input2, World2 } from './types.ts';
import { createWorld2, resolveWorldOptions } from './world.ts';

export type InputLog2 = {
  readonly v: 1;
  readonly scenario: string;
  readonly seed: number;
  options?: Pick<World2, 'difficulty' | 'settings'>;
  end: number;
  readonly entries: [tick: number, input: Input2][];
};

const optionalDefaults = {
  mode: null, swap: null, reload: false, drop: false, take: null,
} as const satisfies Partial<Input2>;
type OptionalControl = keyof typeof optionalDefaults;
type RequiredControls = Required<Omit<Input2, OptionalControl>>;
const optionalFields = Object.keys(optionalDefaults) as OptionalControl[];
const idle: Readonly<RequiredControls> = NEUTRAL;
const inputFields = Object.keys(idle) as (keyof RequiredControls)[];
const defaultOptions = resolveWorldOptions();

/** Record immediately before stepping. End is the first tick outside the recording. */
export function record2(log: InputLog2, world: World2, input: Input2): void {
  if (world.status !== 'playing') return;
  if (log.scenario !== world.scenarioId || log.seed !== world.seed) throw new Error('Replay log does not match the world');
  if (log.end !== world.tick) throw new Error('Replay recording requires consecutive ticks');

  const { difficulty, settings } = log.options ?? defaultOptions;
  if (world.difficulty !== difficulty || world.settings.autoReload !== settings.autoReload
    || world.settings.autoSidearm !== settings.autoSidearm) {
    if (log.end !== 0 || log.options) throw new Error('Replay log does not match world settings');
    log.options = { difficulty: world.difficulty, settings: { ...world.settings } };
  }

  const previous: Input2 = log.entries.at(-1)?.[1] ?? idle;
  const sample: Input2 = {
    ...input,
    mx: Number.isFinite(input.mx) ? input.mx : 0,
    my: Number.isFinite(input.my) ? input.my : 0,
    tap: Number.isFinite(input.tap) ? input.tap : null,
  };
  for (const field of optionalFields) {
    if (sample[field] == null || sample[field] === optionalDefaults[field]) delete sample[field];
  }
  const optionalChanged = optionalFields.some((field) => {
    const neutral = optionalDefaults[field];
    return (previous[field] ?? neutral) !== (sample[field] ?? neutral);
  });
  if (optionalChanged || inputFields.some((field) => previous[field] !== sample[field])) {
    log.entries.push([world.tick, sample]);
  }
  log.end = world.tick + 1;
}

export function playLog2(log: InputLog2, scenario: Scenario2): World2 {
  if (log.scenario !== scenario.id) throw new Error(`Replay scenario ${log.scenario} does not match ${scenario.id}`);
  if (log.v !== 1) throw new Error('Unsupported replay log version');
  if (!Number.isSafeInteger(log.end) || log.end < 0) throw new Error('Invalid replay end tick');

  const world = createWorld2(scenario, log.seed, log.options);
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
