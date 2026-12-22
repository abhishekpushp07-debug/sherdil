import assert from 'node:assert/strict';
import { test } from 'node:test';
import { coinsForDay, DAILY_COINS } from '../../src/app/daily.ts';

test('daily table: seven days, 100 up to 700', () => {
  const amounts = [100, 150, 200, 250, 300, 400, 700];
  assert.deepEqual(DAILY_COINS, amounts);
  for (const [index, coins] of amounts.entries()) assert.equal(coinsForDay(index + 1), coins);
  for (const day of [0, 8, -1, 1.5, Infinity, NaN]) assert.equal(coinsForDay(day), 100);
});
