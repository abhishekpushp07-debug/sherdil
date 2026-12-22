import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fakeAds } from '../../src/platform/ads.ts';

test('ads: fake waits before resolving', async () => {
  const delays: number[] = [];
  const ads = fakeAds((milliseconds) => {
    delays.push(milliseconds);
    return Promise.resolve();
  });
  await ads.showRewarded();
  assert.deepEqual(delays, [1000]);
});

test('ads: rewarded gives a result', async () => {
  const wait = () => Promise.resolve();
  assert.deepEqual(await fakeAds(wait).showRewarded(), { kind: 'earned' });
  for (const rewarded of ['earned', 'closed', 'unavailable'] as const) {
    const ads = fakeAds(wait, { rewarded });
    assert.deepEqual(await ads.showRewarded(), { kind: rewarded });
  }
});
