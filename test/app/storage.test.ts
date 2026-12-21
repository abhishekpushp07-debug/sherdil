import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { openProfile } from '../../src/platform/storage.ts';

const key = 'sher-choti-save-v1', bak = key + '-bak';
const current = JSON.stringify({ ...newSave(), coins: 15 });
const old = JSON.stringify({ blood: false, lang: 2, stars: { 1: 3 } });
const future = '{"v":2}';

function memory(primary?: string, backup?: string) {
  const data = new Map<string, string>();
  if (primary !== undefined) data.set(key, primary);
  if (backup !== undefined) data.set(bak, backup);
  const writes: string[] = [];
  return {
    data, writes,
    getItem: (name: string) => data.get(name) ?? null,
    setItem(name: string, value: string) {
      writes.push(name);
      data.set(name, value);
    },
  };
}

test('opening an empty, current or prototype profile never writes', () => {
  for (const [store, coins, stars] of [
    [memory(), 0, {}], [memory(current, old), 15, {}], [memory(old), 0, { 1: 3 }],
  ] as const) {
    const { save, status } = openProfile(() => store);
    assert.equal(status, 'ok');
    assert.equal(save.coins, coins);
    assert.deepEqual(save.stars, stars);
    assert.deepEqual(store.writes, []);
  }
});

test('a missing or corrupt primary recovers the backup, with reset only after both fail', () => {
  for (const raw of [undefined, '{', '{"v":1}']) {
    const store = memory(raw, old);
    const profile = openProfile(() => store);
    assert.equal(profile.status, 'recovered');
    assert.deepEqual(profile.save.stars, { 1: 3 });
    assert.deepEqual(store.writes, []);
  }
  for (const store of [memory('{'), memory('{}', 'bad'), memory(undefined, 'bad')]) {
    const profile = openProfile(() => store);
    assert.equal(profile.status, 'reset');
    assert.deepEqual(profile.save, newSave());
    assert.deepEqual(store.writes, []);
  }
});

test('newer data in either slot requests an update and never promotes an older backup', () => {
  for (const store of [memory(future, old), memory('bad', future), memory(current, future)]) {
    const profile = openProfile(() => store);
    assert.equal(profile.status, 'future');
    assert.deepEqual(profile.save.stars, {});
    assert.deepEqual(store.writes, []);
  }
});

test('blocked storage or reads cannot prevent opening the game', () => {
  const blocked = (): never => { throw new Error('blocked'); };
  assert.equal(openProfile(blocked).status, 'unavailable');
  for (const failed of [key, bak]) {
    const store = memory(current, current);
    const profile = openProfile(() => ({
      ...store, getItem: name => name === failed ? blocked() : store.getItem(name),
    }));
    assert.equal(profile.status, 'unavailable');
    assert.equal(profile.save.coins, 15);
    assert.deepEqual(store.writes, []);
  }
});
