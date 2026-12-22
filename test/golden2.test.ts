import assert from 'node:assert/strict';
import { readFileSync, writeFileSync } from 'node:fs';
import { test } from 'node:test';
import { scriptBot } from '../src/core2/bot2.ts';
import { fingerprint2 } from '../src/core2/fingerprint.ts';
import { playLog2, record2, type InputLog2 } from '../src/core2/replay.ts';
import { range } from '../src/core2/scenarios/range.ts';
import { step2 } from '../src/core2/step.ts';
import { createWorld2 } from '../src/core2/world.ts';

type Fingerprints = Record<string, string>;
const file = new URL('./golden2.json', import.meta.url);

export function compare(recorded: Fingerprints, actual: Fingerprints): string[] {
  const errors: string[] = [];
  for (const [key, value] of Object.entries(actual)) {
    if (!Object.hasOwn(recorded, key)) errors.push(`${key} is missing a recording`);
    else if (recorded[key] !== value) errors.push(`${key} expected ${recorded[key]}, got ${value}`);
  }
  for (const key of Object.keys(recorded)) {
    if (!Object.hasOwn(actual, key)) errors.push(`${key} has an extra recording`);
  }
  return errors;
}

test('golden2: recorded runs keep their fingerprints', () => {
  const scripts = [
    [1, scriptBot([[0, { my: -1 }], [240, { mx: -1 }], [330, { stance: 'crouch', holdFire: true }]])],
    [2, scriptBot([[0, { mx: 1, my: -1, sprint: true }], [210, { my: -1 }], [480, { tap: 6 }]])],
    [3, scriptBot([[60, { my: 1 }], [360, { mx: -1, my: -1 }], [540, { stance: 'prone' }]])],
  ] as const;
  const actual: Fingerprints = {};
  const positions = new Set<string>();
  for (const [seed, bot] of scripts) {
    const scenario = range();
    const world = createWorld2(scenario, seed);
    const log: InputLog2 = { v: 1, scenario: scenario.id, seed, end: 0, entries: [] };
    for (let tick = 0; tick < 900; tick++) {
      const input = bot(world);
      record2(log, world, input);
      step2(world, input);
    }
    const key = `${scenario.id}/${seed}`;
    const replay = playLog2(log, scenario);
    assert.equal(replay.tick, 900, key);
    actual[key] = fingerprint2(replay);
    assert.equal(actual[key], fingerprint2(world), key);
    positions.add(`${replay.soldier.pos.x},${replay.soldier.pos.y}`);
  }
  assert.equal(positions.size, 3, 'The three routes must reach different positions');

  if (process.env['UPDATE_GOLDEN'] === '1') {
    writeFileSync(file, JSON.stringify(actual, null, 2) + '\n');
    return;
  }
  const recorded = JSON.parse(readFileSync(file, 'utf8')) as Fingerprints;
  assert.deepEqual(compare(recorded, actual), []);
});

test('golden2: a changed fingerprint is reported', () => {
  const recorded = { 'range/1': 'first', 'range/2': 'second' };
  assert.deepEqual(compare(recorded, { ...recorded, 'range/2': 'changed' }), [
    'range/2 expected second, got changed',
  ]);
  assert.deepEqual(compare(recorded, { 'range/1': 'first' }), ['range/2 has an extra recording']);
  assert.deepEqual(compare({}, { 'range/1': 'first' }), ['range/1 is missing a recording']);
});
