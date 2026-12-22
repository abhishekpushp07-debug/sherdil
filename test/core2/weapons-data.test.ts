import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

test('weapons: core2 numbers equal the table', async () => {
  const { WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const design = JSON.parse(readFileSync(new URL('../../design2/weapons.json', import.meta.url), 'utf8')) as
    ({ id: string; name: string; feel: string; role: string } & Record<string, unknown>)[];
  const expected = Object.fromEntries(design.map(({ id, name, feel, role, ...balance }) => [id, balance]));

  assert.equal(design.length, 12);
  assert.equal(Object.keys(expected).length, 12);
  assert.deepEqual(WEAPONS2, expected);
  assert.equal(WEAPONS2.khukri.cal, null);
});
