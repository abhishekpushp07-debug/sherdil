import assert from 'node:assert/strict';
import { test } from 'node:test';
import { canShowAd, fakeAds, NO_AD_SCREENS } from '../../src/platform/ads.ts';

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

test('ads: busy means not ready', async () => {
  const waits: { resolve: () => void; reject: (error: Error) => void }[] = [];
  const ads = fakeAds(() => new Promise<void>((resolve, reject) => {
    waits.push({ resolve, reject });
  }));
  const nextWait = () => {
    const pending = waits.shift();
    assert.ok(pending);
    return pending;
  };

  assert.equal(ads.isReady(), true);
  const reward = ads.showRewarded();
  assert.equal(ads.isReady(), false);
  assert.deepEqual(await ads.showRewarded(), { kind: 'unavailable' });
  assert.deepEqual(await ads.showInterstitial(), { kind: 'unavailable' });
  assert.equal(waits.length, 1);
  nextWait().resolve();
  assert.deepEqual(await reward, { kind: 'earned' });
  assert.equal(ads.isReady(), true);

  const interstitial = ads.showInterstitial();
  assert.equal(ads.isReady(), false);
  assert.deepEqual(await ads.showRewarded(), { kind: 'unavailable' });
  nextWait().resolve();
  assert.deepEqual(await interstitial, { kind: 'shown' });

  const interrupted = ads.showInterstitial();
  nextWait().reject(new Error('Interrupted fake wait'));
  assert.deepEqual(await interrupted, { kind: 'unavailable' });
  assert.equal(ads.isReady(), true);
  assert.equal(ads.interstitialsShown, 1);

  const retry = ads.showRewarded();
  nextWait().resolve();
  assert.deepEqual(await retry, { kind: 'earned' });
  assert.equal(ads.isReady(), true);
});

test('ads: banned screens', () => {
  assert.deepEqual(NO_AD_SCREENS, ['tribute', 'title', 'story', 'flag']);
  assert.ok(Object.isFrozen(NO_AD_SCREENS));
  for (const id of [...NO_AD_SCREENS, ' Title ', '', '   ']) assert.equal(canShowAd(id), false, id);
  assert.equal(Reflect.apply(canShowAd, null, []), false);
  assert.equal(canShowAd('win'), true);
});
