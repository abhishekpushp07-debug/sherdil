import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createPlatform } from '../../src/platform/index.ts';

test('platform: picks browser parts', () => {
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
  const platform = createPlatform(env);
  assert.equal(platform.storage.persistent, true);
  platform.storage.set('profile', 'saved');
  assert.equal(values.get('profile'), 'saved');
  assert.equal(platform.storage.get('profile'), 'saved');
  platform.haptics.buzz('tap');
  assert.deepEqual(env.pulses, [10]);
});
