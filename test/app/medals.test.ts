import assert from 'node:assert/strict';
import { test } from 'node:test';
import table from '../../design/medals.json' with { type: 'json' };
import { MEDAL_IDS, MEDALS } from '../../src/app/medals.ts';

test('medals table: 46 unique ids and positive coins', () => {
  assert.equal(MEDALS.length, 46);
  assert.equal(new Set(MEDAL_IDS).size, 46);
  assert.deepEqual(MEDAL_IDS, table.map(row => row.id));
  assert.deepEqual(MEDALS, table);
  for (const { name, how, coins } of MEDALS) {
    assert.ok(name.trim() && how.trim());
    assert.ok(Number.isSafeInteger(coins) && coins > 0);
  }
});
