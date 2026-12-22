import assert from 'node:assert/strict';
import { test } from 'node:test';
import { browserPlatform, createPlatform } from '../../src/platform/index.ts';
import { fakePlatform } from './fakes.ts';

function fakeBrowser() {
  const values = new Map<string, string>();
  const env = {
    localStorage: {
      getItem: (key: string) => values.get(key) ?? null,
      setItem(key: string, value: string) { values.set(key, value); },
      removeItem(key: string) { values.delete(key); },
    },
    pulses: [] as number[],
    vibrate(milliseconds: number) { this.pulses.push(milliseconds); },
  };
  return { env, values };
}

test('platform: picks browser parts', () => {
  const { env, values } = fakeBrowser();
  const platform = createPlatform(env);
  assert.equal(platform.storage.persistent, true);
  platform.storage.set('profile', 'saved');
  assert.equal(values.get('profile'), 'saved');
  assert.equal(platform.storage.get('profile'), 'saved');
  platform.haptics.buzz('tap');
  assert.deepEqual(env.pulses, [10]);
});

test('platform: works headless', async () => {
  for (const platform of [createPlatform({}), browserPlatform({}), browserPlatform({
    get window(): never { throw new Error('window denied'); },
    get navigator(): never { throw new Error('navigator denied'); },
  })]) {
    assert.equal(platform.storage.persistent, false);
    platform.storage.set('profile', 'session');
    assert.equal(platform.storage.get('profile'), 'session');
    assert.doesNotThrow(() => platform.haptics.buzz('hurt'));
    assert.match(platform.clock.today(), /^\d{4}-\d{2}-\d{2}$/);
    assert.ok(Number.isFinite(platform.clock.now()));
    assert.deepEqual(await platform.net.loadSave(), { kind: 'offline' });
  }

  const { env, values } = fakeBrowser();
  const browser = browserPlatform({ window: env, navigator: env });
  browser.storage.set('profile', 'persisted');
  browser.haptics.buzz('boom');
  assert.equal(values.get('profile'), 'persisted');
  assert.deepEqual(env.pulses, [70]);
  const denied = browserPlatform({
    window: { get localStorage(): never { throw new Error('storage denied'); } },
    navigator: { vibrate() { throw new Error('vibration denied'); } },
  });
  assert.equal(denied.storage.persistent, false);
  assert.doesNotThrow(() => denied.haptics.buzz('tap'));
});

test('platform: fake parts are usable', async () => {
  const platform = fakePlatform({ claimDaily: { kind: 'paid', coins: 50 } });
  platform.storage.set('profile', 'test value');
  assert.equal(platform.storage.get('profile'), 'test value');
  assert.equal(platform.storage.persistent, false);
  assert.doesNotThrow(() => platform.haptics.buzz('tap'));
  assert.deepEqual(await platform.ads.showRewarded('win'), { kind: 'earned' });
  assert.deepEqual(await platform.net.claimDaily(), { kind: 'paid', coins: 50 });
  assert.deepEqual(platform.net.calls, [{ name: 'claimDaily', args: [] }]);

  const evening = Date.UTC(2026, 1, 7, 18, 30);
  platform.clock.set(evening);
  assert.equal(platform.clock.now(), evening);
  assert.equal(platform.clock.today(), '2026-02-08');
});
