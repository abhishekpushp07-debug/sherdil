import assert from 'node:assert/strict';
import { test } from 'node:test';
import { BACKUP_KEY, SAVE_KEY } from '../../src/app/save.ts';
import { memoryStorage, openProfile } from '../../src/platform/storage.ts';

test('records name write: publish only a verified local name change', () => {
  const disk = memoryStorage();
  let reject = false;
  const profile = openProfile(() => ({
    ...disk,
    set(key, value) {
      if (key !== SAVE_KEY || !reject) disk.set(key, value);
    },
  }));
  profile.save.coins = 42;
  profile.save.stars[1] = 2;
  assert.equal(profile.persist(), true);
  const original = disk.get(SAVE_KEY);
  reject = true;
  assert.equal(profile.persistName('Hill Watch'), false);
  assert.equal(profile.save.name, 'Fauji');
  assert.equal(disk.get(SAVE_KEY), original);
  assert.equal(disk.get(BACKUP_KEY), original);
  reject = false;
  assert.equal(profile.persistName('  Hill  Watch  '), true);
  assert.equal(profile.save.name, 'Hill Watch');
  assert.equal(profile.save.coins, 42);
  assert.equal(profile.save.stars[1], 2);
  assert.deepEqual(openProfile(() => disk).save, profile.save);
  const updated = disk.get(SAVE_KEY);
  assert.equal(profile.persistName('ab'), false);
  assert.equal(disk.get(SAVE_KEY), updated);
});

test('records name write: protect a newer or stale local slot', () => {
  const disk = memoryStorage();
  const current = openProfile(() => disk);
  assert.equal(current.persist(), true);
  const stale = openProfile(() => disk);
  assert.equal(current.persistName('Hill Watch'), true);
  assert.equal(stale.persistName('Snow Guest'), false);
  assert.equal(stale.save.name, 'Fauji');
  assert.equal(openProfile(() => disk).save.name, 'Hill Watch');
  assert.equal(openProfile(() => ({ ...disk, persistent: false })).persistName('Snow Guest'), false);
  const future = JSON.stringify({ v: 999 });
  disk.set(SAVE_KEY, future);
  const guarded = openProfile(() => disk);
  assert.equal(guarded.status, 'future');
  assert.equal(guarded.persistName('Snow Guest'), false);
  assert.equal(disk.get(SAVE_KEY), future);
});
