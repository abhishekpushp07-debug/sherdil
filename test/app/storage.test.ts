import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { browserStorage, memoryStorage, openProfile, safeStorage } from '../../src/platform/storage.ts';

const key = 'sher-choti-save-v1', bak = key + '-bak';
const current = JSON.stringify({ ...newSave(), coins: 15 });
const old = JSON.stringify({ blood: false, lang: 2, stars: { 1: 3 } });
const future = '{"v":3}';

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

test('storage: memory keeps a value', () => {
  const storage = memoryStorage();
  assert.equal(storage.get('profile'), null);
  storage.set('profile', '');
  assert.equal(storage.get('profile'), '');
  storage.set('profile', 'new value');
  storage.set('backup', 'previous value');
  assert.equal(storage.get('profile'), 'new value');
  assert.equal(memoryStorage().get('profile'), null);
  storage.remove('profile');
  storage.remove('profile');
  assert.equal(storage.get('profile'), null);
  assert.equal(storage.get('backup'), 'previous value');
});

test('storage: browser writes through', () => {
  const native = {
    values: new Map<string, string>(),
    calls: [] as string[][],
    getItem(name: string) {
      this.calls.push(['get', name]);
      return this.values.get(name) ?? null;
    },
    setItem(name: string, value: string) {
      this.calls.push(['set', name, value]);
      this.values.set(name, value);
    },
    removeItem(name: string) {
      this.calls.push(['remove', name]);
      this.values.delete(name);
    },
  };
  const storage = browserStorage(native);
  assert.equal(storage.get('profile'), null);
  storage.set('profile', 'saved profile');
  assert.equal(native.values.get('profile'), 'saved profile');
  assert.equal(storage.get('profile'), 'saved profile');
  storage.remove('profile');
  assert.equal(storage.get('profile'), null);
  assert.deepEqual(native.calls, [
    ['get', 'profile'], ['set', 'profile', 'saved profile'], ['get', 'profile'], ['remove', 'profile'], ['get', 'profile'],
  ]);
});

test('storage: falls back when the store throws', () => {
  for (const operation of ['get', 'set', 'remove'] as const) {
    const native = memoryStorage();
    native.set('profile', 'stored');
    let failing = false;
    const fail = (name: string) => {
      if (failing && name === operation) throw new Error('storage denied');
    };
    const storage = browserStorage({
      getItem(name) { fail('get'); return native.get(name); },
      setItem(name, value) { fail('set'); native.set(name, value); },
      removeItem(name) { fail('remove'); native.remove(name); },
    });
    assert.equal(storage.persistent, true);
    assert.equal(storage.get('profile'), 'stored');
    storage.set('backup', 'previous');
    failing = true;
    if (operation === 'get') assert.equal(storage.get('profile'), 'stored');
    if (operation === 'set') storage.set('profile', 'session value');
    if (operation === 'remove') storage.remove('profile');
    assert.equal(storage.persistent, false);
    failing = false;
    const expected = operation === 'remove' ? null : operation === 'set' ? 'session value' : 'stored';
    assert.equal(storage.get('profile'), expected);
    assert.equal(storage.get('backup'), 'previous');
    assert.equal(native.get('profile'), 'stored');
    storage.set('new', 'memory only');
    assert.equal(storage.get('new'), 'memory only');
    assert.equal(native.get('new'), null);
  }
});

test('storage: the prototype uses platform storage', () => {
  const blocked = { get localStorage(): never { throw new Error('storage denied'); } };
  const fallback = safeStorage(blocked);
  assert.equal(fallback.persistent, false);
  fallback.set('profile', 'session only');
  assert.equal(fallback.get('profile'), 'session only');
  assert.equal(openProfile(() => safeStorage(blocked)).status, 'unavailable');

  const native = memory(old);
  let denyWrite = false;
  const win = {
    localStorage: {
      getItem: native.getItem,
      setItem(name: string, value: string) {
        if (denyWrite) throw new Error('quota');
        native.setItem(name, value);
      },
      removeItem(name: string) { native.data.delete(name); },
    },
  };
  const profile = openProfile(() => safeStorage(win));
  assert.equal(profile.status, 'ok');
  assert.deepEqual(profile.save.stars, { 1: 3 });
  profile.save.coins = 9;
  assert.equal(profile.persist(), true);
  assert.equal(native.data.get(bak), old);
  const saved = native.data.get(key);
  denyWrite = true;
  profile.save.coins = 10;
  assert.equal(profile.persist(), false);
  assert.equal(profile.status, 'unavailable');
  assert.equal(profile.save.coins, 10);
  assert.equal(native.data.get(key), saved);

  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /\bsafeStorage\(/);
  assert.doesNotMatch(main, /\blocalStorage\b/);
});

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

test('first write stamps v2, later writes rotate the exact previous primary', () => {
  const store = memory();
  const profile = openProfile(() => store);
  const { save, persist } = profile;
  const start = Date.now();
  save.coins = 7;
  assert.equal(persist(), true);
  const first = JSON.stringify(save);
  assert.equal(store.data.get(key), first);
  assert.ok(Date.parse(save.updatedAt) >= start);
  assert.deepEqual(store.writes, [key]);
  save.coins = 8;
  assert.equal(persist(), true);
  assert.deepEqual(store.writes, [key, bak, key]);
  assert.equal(store.data.get(bak), first);
  assert.equal(openProfile(() => store).save.coins, 8);
});

test('migration keeps the exact prototype backup and recovery never copies damaged bytes over it', () => {
  for (const store of [memory(old), memory('bad', old), memory(undefined, old)]) {
    const profile = openProfile(() => store);
    profile.save.music = false;
    assert.equal(profile.persist(), true);
    assert.equal(profile.status, 'ok');
    assert.equal(store.data.get(bak), old);
    assert.deepEqual(openProfile(() => store).save, profile.save);
    const first = store.data.get(key);
    assert.equal(profile.persist(), true);
    assert.equal(store.data.get(bak), first);
  }
});

test('persistent history retains star highs and original medal dates while rejecting invalid balances', () => {
  const store = memory('broken', old);
  const profile = openProfile(() => store);
  const { save, persist } = profile;
  save.stars[1] = 1;
  save.stars[2] = 2;
  save.medals.first = '2024-05-01';
  assert.equal(persist(), true);
  save.stars = { 2: 3 };
  save.medals.first = '2024-05-03';
  assert.equal(persist(), true);
  assert.deepEqual(save.stars, { 1: 3, 2: 3 });
  assert.equal(save.medals.first, '2024-05-01');
  assert.deepEqual(openProfile(() => store).save, save);
  const before = new Map(store.data);
  save.coins = -1;
  assert.equal(persist(), false);
  assert.deepEqual(store.data, before);
});

test('newer versions and unreadable slots always stay read-only', () => {
  for (const store of [memory(future, old), memory('bad', future), memory(current, future), memory(current)]) {
    if (!store.data.has(bak)) store.getItem = () => { throw new Error('blocked'); };
    const profile = openProfile(() => store);
    profile.save.coins++;
    assert.equal(profile.persist(), false);
    assert.deepEqual(store.writes, []);
  }
  assert.equal(openProfile(() => { throw new Error('blocked'); }).persist(), false);
});

test('quota failures keep a usable profile and never report a successful write', () => {
  for (const [store, failed] of [
    [memory(current, old), bak], [memory(current, old), key], [memory('bad', old), key],
  ] as const) {
    const before = store.data.get(key);
    const profile = openProfile(() => ({
      ...store,
      setItem(name, value) {
        if (name === failed) throw new Error('quota');
        store.setItem(name, value);
      },
    }));
    const stamp = profile.save.updatedAt;
    profile.save.coins++;
    assert.equal(profile.persist(), false);
    assert.equal(profile.status, 'unavailable');
    assert.equal(profile.save.updatedAt, stamp);
    assert.equal(store.data.get(key), before);
    assert.equal(store.data.get(bak), before === current && failed === key ? current : old);
    assert.equal(profile.persist(), false);
  }
});

test('a stale tab cannot overwrite a changed primary or backup', () => {
  for (const slot of [key, bak]) {
    for (const changed of [old, future, undefined]) {
      const store = memory(current, current);
      const profile = openProfile(() => store);
      if (changed === undefined) store.data.delete(slot);
      else store.data.set(slot, changed);
      assert.equal(profile.persist(), false);
      assert.equal(profile.status, changed === future ? 'future' : 'unavailable');
      assert.deepEqual(store.writes, []);
    }
  }
});

test('a failed read, dropped write or changed primary during rotation stops the write', () => {
  for (const failure of ['read', 'backup', 'primary', 'changed']) {
    const store = memory(current);
    const profile = openProfile(() => store);
    const write = store.setItem.bind(store);
    if (failure === 'read') store.getItem = () => { throw new Error('blocked'); };
    store.setItem = (name, value) => {
      if (failure === 'backup' && name === bak || failure === 'primary' && name === key) return;
      write(name, value);
      if (failure === 'changed' && name === bak) store.data.set(key, future);
    };
    assert.equal(profile.persist(), false);
    assert.equal(profile.status, failure === 'changed' ? 'future' : 'unavailable');
    assert.equal(store.data.get(key), failure === 'changed' ? future : current);
  }
});

test('profiles keep recoverable data and protect both slots during repair', () => {
  const history = memory(JSON.stringify({ stars: { 1: 2 }, coins: 25, lang: 'bad', updatedAt: 'today' }), 'bad');
  const profile = openProfile(() => history);
  assert.equal(profile.save.coins, 25);
  assert.equal(profile.save.stars[1], 2);
  assert.equal(profile.save.lang, 0);
  assert.deepEqual(history.writes, []);
  assert.equal(profile.persist(), true);
  assert.deepEqual(history.writes, [key]);
  assert.deepEqual(openProfile(() => history).save, profile.save);

  const newer = memory(current, '{"v":2.5}');
  const guarded = openProfile(() => newer);
  assert.equal(guarded.status, 'future');
  assert.equal(guarded.persist(), false);
  assert.deepEqual(newer.writes, []);
});

test('profiles reset: explicit intent clears protected history without overwriting a changed slot', () => {
  const before = JSON.stringify({ ...newSave(), stars: { 1: 3 }, medals: { first: '2025-07-01' }, coins: 67 });
  const store = memory(before);
  const profile = openProfile(() => store);
  const stale = openProfile(() => store);
  Object.assign(profile.save, newSave());
  assert.equal(profile.persist(), true);
  assert.equal(profile.save.stars[1], 3);
  assert.equal(profile.save.medals.first, '2025-07-01');
  const previous = store.data.get(key);
  Object.assign(profile.save, newSave());
  assert.equal(profile.persist('confirmed-reset'), true);
  const loaded = openProfile(() => store);
  assert.deepEqual(loaded.save.stars, {});
  assert.deepEqual(loaded.save.medals, {});
  assert.equal(store.data.get(bak), previous);
  const snapshot = new Map(store.data);
  assert.equal(stale.persist('confirmed-reset'), false);
  assert.deepEqual(store.data, snapshot);
  const ahead = memory(future);
  assert.equal(openProfile(() => ahead).persist('confirmed-reset'), false);
  assert.equal(ahead.data.get(key), future);
});

test('storage: fitting room commits only the chosen kit and publishes after a durable write', () => {
  const original = JSON.stringify({ ...newSave(), coins: 900, stars: { 5: 3 } });
  const disk = memory(original);
  const profile = openProfile(() => disk);
  const offer = structuredClone(profile.save);
  offer.coins -= 500;
  offer.owned.uniforms.push('snow');
  offer.wearing.uniform = 'snow';
  offer.stars[5] = 0;
  offer.music = false;
  const write = disk.setItem;
  disk.setItem = (name, value) => {
    assert.equal(profile.save.coins,900);
    if (name === key) throw new Error('full');
    write(name,value);
  };
  assert.equal(profile.persistKit(offer),false);
  assert.deepEqual(profile.save,JSON.parse(original));
  assert.equal(disk.getItem(key),original);
  disk.setItem = write;
  assert.equal(profile.persistKit(offer),true);
  assert.equal(disk.getItem(bak),original);
  const reloaded = openProfile(() => disk);
  assert.deepEqual(reloaded.save,profile.save);
  assert.equal(profile.save.coins,400);
  assert.equal(profile.save.wearing.uniform,'snow');
  assert.equal(profile.save.music,true);
  assert.equal(profile.save.stars[5],3);
  disk.data.set(key,future);
  assert.equal(profile.persistKit(offer),false);
  assert.equal(disk.getItem(key),future);
});

test('storage: daily wallet stays intact on write failure, stale response and replay', () => {
  const original = { ...newSave(), coins: 110, stars: { 5: 2 } };
  const disk = memory(JSON.stringify(original));
  const profile = openProfile(() => disk);
  const reward = structuredClone(original);
  reward.coins += 700;
  reward.daily.lastDay = '2026-12-22';
  reward.daily.streakDay = reward.daily.claims = 7;
  reward.medals.roz_7 = '2026-12-22';
  const write = disk.setItem;
  disk.setItem = (slot, value) => {
    if (slot === key) throw new Error('full');
    write(slot, value);
  };
  assert.equal(profile.persistDaily(original, reward), false);
  assert.deepEqual(profile.save, original);
  assert.equal(disk.getItem(key), JSON.stringify(original));
  disk.setItem = write;
  profile.save.music = false;
  profile.save.coins = 10;
  assert.equal(profile.persistDaily(original, reward), false);
  profile.save.coins = original.coins;
  assert.equal(profile.persistDaily(original, reward), true);
  assert.equal(profile.persistDaily(original, reward), false);
  const saved = openProfile(() => disk).save;
  assert.equal(saved.music, false);
  assert.deepEqual(saved.medals, reward.medals);
  assert.deepEqual(saved.daily, reward.daily);
  assert.equal(saved.coins, reward.coins);
  assert.equal(saved.stars[5], 2);
  const replay = structuredClone(saved);
  replay.coins += 700;
  disk.data.set(key, future);
  assert.equal(profile.persistDaily(saved, replay), false);
  assert.equal(disk.getItem(key), future);
});
