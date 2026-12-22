import assert from 'node:assert/strict';
import { test } from 'node:test';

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
