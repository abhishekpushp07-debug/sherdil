import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';
import { botByName } from '../../src/core2/bot2.ts';
import { runScenario } from '../../src/core2/run.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';

test('play2: a seed or a range is read', async () => {
  const { parseSeeds } = await import('../../tools/play2.ts');
  assert.deepEqual(parseSeeds('3'), [3]);
  assert.deepEqual(parseSeeds('0'), [0]);
  assert.deepEqual(parseSeeds('003'), [3]);
  assert.deepEqual(parseSeeds('1-10'), [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]);
  assert.deepEqual(parseSeeds('5-5'), [5]);
  const last = Number.MAX_SAFE_INTEGER;
  assert.deepEqual(parseSeeds(`${last - 1}-${last}`), [last - 1, last]);

  const fullBatch = parseSeeds('1-10000');
  assert.equal(fullBatch?.length, 10000);
  assert.equal(fullBatch?.at(-1), 10000);

  for (const bad of [
    '', '0x', '0x10', '5-1', '1-2-3', '3-', '-3', '+3', '3.0', '3e2',
    ' 3', '3\n', '1- 3', '1-10001', `0-${last}`, `${last + 1}`, `1-${last + 1}`,
  ]) {
    assert.equal(parseSeeds(bad), null, JSON.stringify(bad));
  }
});

test('play2: no seed runs one reproducible scenario', () => {
  const entry = fileURLToPath(new URL('../../tools/play2.ts', import.meta.url));
  const play = (...args: string[]) => spawnSync(process.execPath, [entry, 'range', ...args], { encoding: 'utf8' });
  const bot = botByName('main');
  assert.ok(bot);

  const implicit = play();
  assert.equal(implicit.status, 0, implicit.stderr);
  assert.equal(implicit.stderr, '');
  const explicit = play('1');
  assert.equal(explicit.status, 0, explicit.stderr);
  assert.equal(explicit.stderr, '');
  const expected = runScenario(SCENARIOS.range(), 1, bot, 36_000);
  assert.equal(implicit.stdout, `range seed 1 ticks ${expected.ticks} status ${expected.status} fp ${expected.fingerprint}\n`);
  assert.equal(implicit.stdout, explicit.stdout);

  const range = play('2-3', '--ticks', '7');
  assert.equal(range.status, 0, range.stderr);
  assert.equal(range.stderr, '');
  const outcomes = [2, 3].map((seed) => ({ seed, ...runScenario(SCENARIOS.range(), seed, bot, 7) }));
  const lines = outcomes.map(({ seed, ticks, status, fingerprint }) =>
    `range seed ${seed} ticks ${ticks} status ${status} fp ${fingerprint}`);
  const wins = outcomes.filter(({ status }) => status === 'won').length;
  assert.equal(range.stdout, `${lines.join('\n')}\nwins ${wins}/2\n`);

  for (const seed of ['', 'invalid']) {
    const bad = play(seed);
    assert.equal(bad.status, 1);
    assert.equal(bad.stdout, '');
    assert.match(bad.stderr, /Invalid seed or range/);
  }
});
