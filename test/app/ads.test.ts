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

test('ads: interstitial resolves', async () => {
  const wait = () => Promise.resolve();
  const ready = fakeAds(wait);
  assert.equal(ready.interstitialsShown, 0);
  assert.deepEqual(await ready.showInterstitial(), { kind: 'shown' });
  assert.deepEqual(await ready.showInterstitial(), { kind: 'shown' });
  assert.equal(ready.interstitialsShown, 2);

  const offline = fakeAds(wait, { interstitial: 'unavailable' });
  assert.deepEqual(await offline.showInterstitial(), { kind: 'unavailable' });
  assert.equal(offline.interstitialsShown, 0);
});
