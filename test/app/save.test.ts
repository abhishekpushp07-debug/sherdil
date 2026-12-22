import assert from 'node:assert/strict';
import { test } from 'node:test';
import { BACKUP_KEY, createSaver, decodeSave, loadSave, migrate, newSave, SAVE_KEY, validate, writeSave, type Save, recordBest, recordStars, addCoins, spendCoins, awardMedal, applyTotals, exportText, importText, finishMission } from '../../src/app/save.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { memoryStorage } from '../../src/platform/storage.ts';
import { recordResult } from '../../src/app/progress.ts';
import samples from './save-samples.json' with { type: 'json' };

test('fresh v2 profiles contain all defaults and no personal details', () => {
  const save: Save = newSave();
  assert.deepEqual(save, {
    v: 2, comfort: { lessShake: false, bigText: false, leftPause: false, holdSkip: 'normal', numbers: 'latin' },
    playerId: null, name: 'Fauji', lang: 0, blood: true, sound: true, music: true, vibrate: true, shake: true,
    birthYear: null, adsPersonal: false, stars: {}, marks: {}, best: {}, endlessBest: 0, coins: 0,
    totals: {
      runs: 0, wins: 0, kills: 0, seconds: 0,
      byKind: { sipahi: 0, tez: 0, bhaari: 0, bunker: 0, sniper: 0, top: 0, drone: 0, boss: 0 },
    },
    owned: { uniforms: ['jungle'], guns: ['steel'], helmets: ['standard'] },
    wearing: { uniform: 'jungle', gun: 'steel', helmet: 'standard' },
    medals: {}, daily: { lastDay: null, streakDay: 0, claims: 0, unsentDay: null }, seen: [],
    cloudVersion: 0, updatedAt: '1970-01-01T00:00:00.000Z',
  });
});

test('save: new save is empty', () => {
  const now = '2026-01-02T03:04:05.000Z';
  const save = newSave(now);
  assert.equal(save.updatedAt, now);
  assert.equal(save.coins, 0);
  assert.deepEqual(save.stars, {});
  assert.equal(save.totals.kills, 0);
  assert.ok(save.blood && save.sound && save.music && save.vibrate);
  assert.equal(save.lang, 0);
  assert.equal(save.adsPersonal, false);
  assert.deepEqual(save.owned, { uniforms: ['jungle'], guns: ['steel'], helmets: ['standard'] });
  assert.deepEqual(save.wearing, { uniform: 'jungle', gun: 'steel', helmet: 'standard' });
});

const repairTime = '2026-01-02T03:04:05.000Z';

test('save: missing shake loads as on', () => {
  const save = { ...newSave(repairTime), stars: { 4: 3 }, coins: 73, blood: false };
  assert.equal(save.shake, true);
  const storage = memoryStorage();
  storage.set(BACKUP_KEY, JSON.stringify(newSave()));
  for (const shake of [undefined, null, 'false', 0, [], false, true]) {
    const raw = JSON.stringify({ ...save, shake });
    const expected = { ...save, shake: shake !== false };
    storage.set(SAVE_KEY, raw);
    assert.deepEqual(loadSave(storage, repairTime), { kind: 'ok', save: expected });
    assert.deepEqual(validate(JSON.parse(raw), repairTime), expected);
    assert.deepEqual(decodeSave(raw), { kind: 'ok', save: expected });
    assert.deepEqual(importText(raw, repairTime), { kind: 'ok', save: expected });
  }
  const { v, shake, ...legacy } = save;
  assert.deepEqual(migrate(legacy), save);
  assert.equal(migrate({ v: 0, stars: { 4: 3 }, lang: 1, blood: false })?.shake, true);
});

test('save load: backup', () => {
  const storage = memoryStorage();
  assert.deepEqual(loadSave(storage, repairTime), { kind: 'fresh', save: newSave(repairTime) });

  const backup = { ...newSave(), coins: 17 };
  storage.set(BACKUP_KEY, JSON.stringify(backup));
  for (const raw of ['{', 'null', '{"v":1,"stars":{"1":9}}']) {
    storage.set(SAVE_KEY, raw);
    assert.deepEqual(loadSave(storage, repairTime), { kind: 'backup', save: backup });
    assert.equal(storage.get(SAVE_KEY), raw);
  }
  const main = newSave();
  main.owned.uniforms = ['default'];
  main.wearing.uniform = 'default';
  storage.set(SAVE_KEY, JSON.stringify(main));
  assert.deepEqual(loadSave(storage, repairTime), { kind: 'ok', save: main });

  storage.set(BACKUP_KEY, '{');
  storage.set(SAVE_KEY, '{"v":1,"stars":{"1":9}}');
  assert.deepEqual(loadSave(storage, repairTime), { kind: 'ok', save: { ...newSave(repairTime), stars: { 1: 3 } } });
});

test('save load: newer version', () => {
  const storage = memoryStorage();
  const original = JSON.stringify(newSave());
  const future = ' { "v": 3, "future": [1, 2] } ';
  for (const [main, backup] of [[future, original], [original, future], ['{', '{"v":2.5}']] as const) {
    storage.set(SAVE_KEY, main);
    storage.set(BACKUP_KEY, backup);
    assert.deepEqual(loadSave(storage, repairTime), { kind: 'newer' });
    assert.equal(storage.get(SAVE_KEY), main);
    assert.equal(storage.get(BACKUP_KEY), backup);
  }
  storage.set(SAVE_KEY, '{');
  storage.set(BACKUP_KEY, '[');
  const reset = { kind: 'reset', save: newSave(repairTime) };
  assert.deepEqual(loadSave(storage, repairTime), reset);
  storage.remove(SAVE_KEY);
  assert.deepEqual(loadSave(storage, repairTime), reset);
});

test('save write: backup', () => {
  const memory = memoryStorage();
  const writes: string[] = [];
  const storage = {
    get: memory.get,
    set(key: string, value: string) {
      writes.push(key);
      memory.set(key, value);
    },
  };
  const save = newSave();
  assert.deepEqual(writeSave(storage, save, repairTime), { kind: 'ok' });
  assert.equal(save.updatedAt, repairTime);
  const first = JSON.stringify(save);
  assert.equal(storage.get(SAVE_KEY), first);
  assert.equal(storage.get(BACKUP_KEY), null);

  save.coins = 25;
  const later = '2026-01-03T00:00:00.000Z';
  assert.deepEqual(writeSave(storage, save, later), { kind: 'ok' });
  assert.deepEqual(writes, [SAVE_KEY, BACKUP_KEY, SAVE_KEY]);
  assert.equal(storage.get(BACKUP_KEY), first);
  assert.equal(storage.get(SAVE_KEY), JSON.stringify({ ...save, updatedAt: later }));
  for (const broken of ['{', '{"v":1,"coins":5}']) {
    memory.set(SAVE_KEY, broken);
    assert.deepEqual(writeSave(storage, save, later), { kind: 'ok' });
    assert.equal(storage.get(BACKUP_KEY), first);
  }

  const future = ' { "v": 3 } ';
  writes.length = 0;
  assert.deepEqual(writeSave(storage, { ...save, coins: -1 }, repairTime), { kind: 'failed' });
  assert.deepEqual(writes, []);
  for (const [main, backup] of [[first, future], [future, first]] as const) {
    memory.set(SAVE_KEY, main);
    memory.set(BACKUP_KEY, backup);
    assert.deepEqual(writeSave(storage, save, repairTime), { kind: 'failed' });
    assert.equal(save.updatedAt, later);
    assert.deepEqual(writes, []);
  }

  memory.set(SAVE_KEY, first);
  const changed = {
    get: memory.get,
    set(key: string, value: string) {
      memory.set(key, value);
      if (key === BACKUP_KEY) memory.set(SAVE_KEY, future);
    },
  };
  assert.deepEqual(writeSave(changed, save, repairTime), { kind: 'failed' });
  assert.equal(memory.get(SAVE_KEY), future);
  assert.equal(save.updatedAt, later);
});

test('save validate: flags', () => {
  for (const raw of [null, 12, []]) assert.deepEqual(validate(raw, repairTime), newSave(repairTime));
  const mixed = { lang: 7, blood: 'false', sound: false, music: false, vibrate: false, adsPersonal: true };
  assert.deepEqual(validate(mixed, repairTime), {
    ...newSave(repairTime), sound: false, music: false, vibrate: false, adsPersonal: true,
  });
  assert.equal(validate({ lang: 2, blood: false }, repairTime).lang, 2);
  assert.equal(validate({ lang: 1, blood: false }, repairTime).blood, false);
});

test('save validate: numbers', () => {
  const good = { coins: 27.9, endlessBest: 5.25, cloudVersion: 6.5, birthYear: 2002, playerId: 'local-id' };
  assert.deepEqual(validate(good, repairTime), { ...newSave(repairTime), ...good, coins: 27, cloudVersion: 6 });

  const bad = { coins: -1, endlessBest: '23', cloudVersion: Infinity, birthYear: 1800, playerId: 42 };
  assert.deepEqual(validate(bad, repairTime), newSave(repairTime));
  assert.equal(validate({ coins: NaN }, repairTime).coins, 0);
  assert.equal(validate({ birthYear: 2001.5 }, repairTime).birthYear, null);
  for (const birthYear of [1900, 2100]) assert.equal(validate({ birthYear }, repairTime).birthYear, birthYear);
});

test('save validate: records', () => {
  const first = { seconds: 12.5, kills: 6 };
  const stars = { 1: 2, 2: 9, 3: -1, 4: 2.9, 5: NaN, 6: '3', 21: 1, 22: 3, word: 2, '01': 3 };
  const best = {
    1: first,
    2: { seconds: '10', kills: 5 },
    3: { seconds: 10, kills: -1 },
    4: { seconds: Infinity, kills: 1 },
    5: { seconds: 0, kills: 0 },
    22: { seconds: 40, kills: 8 },
    word: { seconds: 10, kills: 1 },
  };
  const save = validate({ stars, best }, repairTime);
  assert.deepEqual(save.stars, { 1: 2, 2: 3, 3: 0, 4: 2, 21: 1 });
  assert.deepEqual(save.best, { 1: first, 5: best[5], 22: best[22] });
  assert.notEqual(save.best[1], first);
});

test('save validate: totals', () => {
  const totals = {
    runs: 'many', wins: 4, kills: 28, seconds: 12.5,
    byKind: { sipahi: 10, tez: 7, bhaari: 4, bunker: -1, sniper: '2', top: NaN, unknown: 30 },
  };
  assert.deepEqual(validate({ totals }, repairTime).totals, {
    runs: 0, wins: 4, kills: 28, seconds: 12.5,
    byKind: { sipahi: 10, tez: 7, bhaari: 4, bunker: 0, sniper: 0, top: 0, drone: 0, boss: 0 },
  });
});

test('save validate: items', () => {
  const owned = { uniforms: ['future', 99, 'future', 'jungle', ''], guns: ['default', 'default'], helmets: [0, 'standard'] };
  const wearing = { uniform: 'unowned', gun: 'default', helmet: 42 };
  const save = validate({ owned, wearing }, repairTime);
  assert.deepEqual(save.owned, { uniforms: ['jungle', 'future'], guns: ['steel', 'default'], helmets: ['standard'] });
  assert.deepEqual(save.wearing, { uniform: 'jungle', gun: 'default', helmet: 'standard' });
  assert.equal(validate({ owned, wearing: { uniform: 'future' } }, repairTime).wearing.uniform, 'future');
  assert.deepEqual(owned.guns, ['default', 'default']);
});

test('save validate: medals and daily', () => {
  const medals = { first: '2024-02-29', second: 4, third: '2025-01-01T12:00:00Z' };
  const daily = { lastDay: '2025-01-01', streakDay: 'two', claims: 9.5 };
  const seen = ['intro', 12, 'intro', 'boss'];
  const save = validate({ medals, daily, seen, updatedAt: false }, repairTime);
  assert.deepEqual(save.medals, { first: medals.first, third: medals.third });
  assert.deepEqual(save.daily, { lastDay: '2025-01-01', streakDay: 0, claims: 9, unsentDay: null });
  assert.deepEqual(save.seen, ['intro', 'boss']);
  assert.equal(save.updatedAt, repairTime);

  const good = newSave('2024-02-29T12:00:00Z');
  good.daily = { lastDay: null, streakDay: 2, claims: 0, unsentDay: null };
  good.seen = ['intro'];
  assert.deepEqual(validate(good, repairTime), good);
  assert.deepEqual(validate({ daily: { lastDay: 12, streakDay: 2.8, claims: -1 } }, repairTime).daily, {
    lastDay: null, streakDay: 2, claims: 0, unsentDay: null,
  });
});

test('save samples: all load', () => {
  for (const sample of samples) {
    const storage = memoryStorage();
    const raw = typeof sample.raw === 'string' ? sample.raw : JSON.stringify(sample.raw);
    storage.set(SAVE_KEY, raw);
    const loaded = loadSave(storage, repairTime);
    assert.equal(loaded.kind, sample.expected.kind, sample.name);
    assert.ok('save' in loaded, sample.name);
    assert.deepEqual(loaded.save.stars, sample.expected.stars, sample.name);
    assert.equal(loaded.save.coins, sample.expected.coins, sample.name);
    assert.equal(storage.get(SAVE_KEY), raw, sample.name);
    if (typeof sample.raw !== 'string' && 'v' in sample.raw) assert.deepEqual(loaded.save, { name: 'Fauji', marks: {}, shake: true, ...sample.raw, v: 2, daily: { ...sample.raw.daily, unsentDay: null }, comfort: newSave().comfort });
  }
});

test('save notices: three languages', () => {
  for (const key of ['save.reset', 'save.update']) {
    const lines = STRINGS[key];
    assert.ok(lines, key);
    assert.equal(lines.length, 3, key);
    for (const line of lines) assert.ok(line.trim().length > 0 && Array.from(line).length < 70, key);
  }
});

test('new profiles never share mutable progress, inventory or settings', () => {
  const a = newSave(), b = newSave();
  const untouched = structuredClone(b);
  a.stars[1] = 2;
  a.best[1] = { seconds: 31, kills: 8 };
  a.totals.runs++;
  a.totals.byKind.sipahi++;
  a.owned.uniforms.push('uniform');
  a.owned.guns.push('gun');
  a.owned.helmets.push('helmet');
  a.wearing.gun = 'gun';
  a.medals.first = '2026-01-01';
  a.daily.claims++;
  a.seen.push('tutorial');
  a.sound = false;
  assert.deepEqual(b, untouched);
});

test('save rule: stars', () => {
  const empty = newSave();
  const high = recordStars(empty, 1, 3);
  const worse = recordStars(high, 1, 1);
  assert.deepEqual(empty.stars, {});
  assert.deepEqual(worse.stars, { 1: 3 });
  assert.notEqual(worse, high);
  assert.deepEqual(recordStars(high, Infinity, 3).stars, high.stars);
  assert.deepEqual(recordStars(high, 2, 4).stars, high.stars);

  const best = recordBest(high, 1, 45.5, 20);
  assert.deepEqual(high.best, {});
  const weaker = recordBest(best, 1, 60, 15);
  assert.deepEqual(weaker.best, best.best);
  assert.notEqual(weaker, best);
  assert.deepEqual(recordBest(best, 1, 40.25, 18).best, { 1: { seconds: 40.25, kills: 20 } });
  assert.deepEqual(recordBest(best, 1, 0, 23).best, { 1: { seconds: 45.5, kills: 23 } });
  const untimed = recordBest(high, 2, 0, 5);
  assert.deepEqual(recordBest(untimed, 2, 50, 4).best, { 2: { seconds: 50, kills: 5 } });
  assert.deepEqual(recordBest(best, 1, NaN, 25).best, best.best);
});

test('save rule: coins', () => {
  const empty = newSave();
  const balance = addCoins(empty, 50);
  assert.equal(empty.coins, 0);
  assert.equal(balance.coins, 50);
  for (const amount of [-1, 0.5, Infinity, NaN]) {
    assert.equal(addCoins(balance, amount).coins, 50);
    assert.deepEqual(spendCoins(balance, amount), { kind: 'short' });
  }
  assert.equal(addCoins(balance, Number.MAX_SAFE_INTEGER).coins, 50);
  assert.deepEqual(spendCoins(balance, 100), { kind: 'short' });
  assert.deepEqual(spendCoins(balance, 50), { kind: 'ok', save: { ...balance, coins: 0 } });
  assert.deepEqual(spendCoins(empty, 0), { kind: 'ok', save: empty });
  assert.equal(balance.coins, 50);
});

test('save rule: medal date', () => {
  const empty = newSave();
  const first = awardMedal(empty, 'pehli_jeet', '2024-02-29');
  assert.deepEqual(empty.medals, {});
  assert.deepEqual(first.medals, { pehli_jeet: '2024-02-29' });
  assert.equal(awardMedal(first, 'pehli_jeet', '2024-03-01'), first);
  const second = awardMedal(first, 'constructor', '2024-03-02T12:00:00.000Z');
  assert.deepEqual(second.medals, { pehli_jeet: '2024-02-29', constructor: '2024-03-02T12:00:00.000Z' });
  assert.deepEqual(first.medals, { pehli_jeet: '2024-02-29' });
  assert.equal(awardMedal(second, 'bad-date', '2025-02-29'), second);
  assert.equal(awardMedal(second, '', '2025-03-01'), second);
});

test('save totals: mission end', () => {
  const start = addCoins(recordStars(newSave(), 1, 3), 35);
  const initial = structuredClone(start.totals);
  const empty = start.totals.byKind;
  const win = { won: true, kills: 5, seconds: 12.5 };
  const loss = { won: false, kills: 3, seconds: 3.25 };
  const won = applyTotals(start, win, { ...empty, sipahi: 4, boss: 1 });
  const played = applyTotals(won, loss, { ...empty, sipahi: 1, drone: 2 });
  assert.deepEqual(start.totals, initial);
  assert.deepEqual(won.totals, { runs: 1, wins: 1, kills: 5, seconds: 12.5, byKind: { ...empty, sipahi: 4, boss: 1 } });
  assert.deepEqual(played.totals, {
    runs: 2, wins: 1, kills: 8, seconds: 15.75, byKind: { ...empty, sipahi: 5, drone: 2, boss: 1 },
  });
  assert.equal(played.stars, start.stars);
  assert.equal(played.coins, 35);
  assert.equal(applyTotals(played, { ...loss, seconds: Infinity }, empty), played);
  assert.equal(applyTotals(played, loss, { ...empty, boss: -1 }), played);
  const full = { ...played, totals: { ...played.totals, runs: Number.MAX_SAFE_INTEGER } };
  assert.equal(applyTotals(full, loss, empty), full);
});

test('save end: applies once', () => {
  const initial = addCoins(newSave(), 35);
  const expected = structuredClone(initial);
  let current = initial;
  const results = [
    { missionId: 1, won: true, stars: 3, seconds: 95.25, kills: 7 },
    { missionId: 2, won: false, stars: 0, seconds: 33, kills: 5 },
    { missionId: 1, won: false, stars: 2, seconds: 12, kills: 10 },
    { missionId: 1, won: true, stars: 1, seconds: 96, kills: 5 },
    { missionId: 1, won: true, stars: 2, seconds: 88, kills: 9 },
    { missionId: 2, won: true, stars: 0, seconds: 0, kills: 2 },
    { missionId: 1, won: true, stars: 1, seconds: 0, kills: 1 },
    { missionId: 21, won: false, stars: 3, seconds: 300, kills: 16 },
    { missionId: 21, won: true, stars: 3, seconds: 270, kills: 24 },
  ];
  for (const [index, result] of results.entries()) {
    const byKind = { ...initial.totals.byKind, sipahi: result.kills - 1, boss: 1 };
    const before = structuredClone(current);
    const settled = finishMission(current, result, byKind);
    recordResult(expected, { ...result, byKind });
    assert.notEqual(settled, current);
    assert.deepEqual(settled, expected);
    assert.deepEqual(current, before);
    assert.equal(settled.totals.runs, index + 1);
    current = settled;
  }

  const unknown = { missionId: 999, won: true, stars: 3, seconds: 10, kills: 0 };
  assert.equal(finishMission(current, unknown, initial.totals.byKind), current);
  assert.equal(current.coins, 35);
  assert.equal(current.endlessBest, 300);
  assert.equal(current.stars[21], undefined);
  assert.equal(current.best[21], undefined);
});

const prototype = { stars: { 1: 0, 2: 3, 11: 2 }, blood: false, lang: 2 };

test('prototype and v0 migrate one step without mutating or sharing old data', () => {
  for (const input of [prototype, { ...prototype, v: 0 }]) {
    const before = structuredClone(input);
    const save = migrate(input);
    assert.ok(save);
    assert.deepEqual(save, { ...newSave(), ...prototype });
    assert.deepEqual(save, migrate(input));
    save.stars[1] = 3;
    assert.deepEqual(input, before);
  }
  assert.deepEqual(migrate({ stars: {}, blood: true, lang: 0 }), newSave());
});

test('migration rejects incomplete or unrecognized formats and invalid settings', () => {
  for (const bad of [
    null, [], {}, { stars: {} }, { ...prototype, v: null }, { ...prototype, v: 1 },
    { ...prototype, v: '0' }, { ...prototype, lang: 3 }, { ...prototype, lang: '2' },
    { ...prototype, blood: 1 }, { ...prototype, coins: 25 },
  ]) assert.equal(migrate(bad), null);
});

test('migration validates all stars before accepting progress', () => {
  for (const stars of [
    [], null, '3', { 1: -1 }, { 1: 2.5 }, { 1: 4 }, { 1: '2' }, { 0: 1 },
    { bad: 1 }, { '01': 2 }, { '1e1': 1 }, { '9007199254740992': 3 },
  ]) assert.equal(migrate({ ...prototype, stars }), null);
});

test('save saver: debounce', () => {
  const writes: number[] = [];
  const timers: { due: number; run: () => void }[] = [];
  let now = 0;
  let cancelled = 0;
  const saver = createSaver((save) => { writes.push(save.coins); }, (run, delay) => {
    assert.equal(delay, 500);
    timers.push({ due: now + delay, run });
    // Let canceled callbacks fire to represent a timer already queued for delivery.
    return () => { cancelled++; };
  });
  function advance(ms: number): void {
    now += ms;
    for (let next = timers[0]; next && next.due <= now; next = timers[0]) {
      timers.shift();
      next.run();
    }
  }
  const change = (coins: number) => saver.change({ ...newSave(), coins });

  saver.flush();
  assert.deepEqual(writes, []);
  change(1);
  advance(200);
  change(2);
  advance(200);
  change(3);
  assert.equal(cancelled, 2);
  advance(499);
  assert.deepEqual(writes, []);
  advance(1);
  assert.deepEqual(writes, [3]);

  change(4);
  saver.flush();
  assert.deepEqual(writes, [3, 4]);
  saver.flush();
  advance(500);
  assert.deepEqual(writes, [3, 4]);

  change(5);
  advance(1000);
  assert.deepEqual(writes, [3, 4, 5]);
  change(6);
  advance(1000);
  assert.deepEqual(writes, [3, 4, 5, 6]);
});

test('save export: round trip', () => {
  const save = newSave(repairTime);
  save.lang = 1;
  save.coins = 42;
  save.best[1] = { seconds: 84.5, kills: 6 };
  save.owned.uniforms = ['legacy-uniform'];
  save.wearing.uniform = 'legacy-uniform';
  save.seen = ['intro\nline', 'intro\nline'];
  const text = exportText(save);
  assert.doesNotMatch(text, /[\r\n]/);
  assert.deepEqual(importText(text, repairTime), { kind: 'ok', save });

  const { v: _version, ...unversioned } = save;
  assert.deepEqual(importText(JSON.stringify(unversioned), repairTime), { kind: 'ok', save });

  const old = { stars: { 1: 3, 22: 2 }, lang: 2, blood: false };
  for (const profile of [old, { ...old, v: 0 }]) {
    assert.deepEqual(importText(JSON.stringify(profile), repairTime), { kind: 'ok', save: migrate(profile) });
  }

  for (const bad of [
    'junk', 'null', '[]', '{}', '{"v":1,"coins":42}', '{"v":0,"stars":{}}',
    JSON.stringify({ ...save, v: 3 }), JSON.stringify({ ...save, lang: 7 }),
    JSON.stringify({ ...unversioned, wearing: undefined }),
  ]) assert.deepEqual(importText(bad, repairTime), { kind: 'bad' });
});

test('decode separates absent, corrupt, legacy and newer records', () => {
  assert.deepEqual(decodeSave(null), { kind: 'empty' });
  for (const raw of ['', '{', 'null', '[]', '42', '{}', '{"v":"2"}', '{"v":-1}', '{"v":1.5}']) {
    assert.deepEqual(decodeSave(raw), { kind: 'invalid' });
  }
  assert.deepEqual(decodeSave('{"v":3}'), { kind: 'future' });
  assert.deepEqual(decodeSave(JSON.stringify(prototype)), { kind: 'ok', save: migrate(prototype) });
  assert.deepEqual(decodeSave(JSON.stringify({ ...prototype, v: 0 })), { kind: 'ok', save: migrate(prototype) });
});

test('decode preserves populated profiles including fractional times and leap days', () => {
  const save = newSave();
  save.playerId = 'id';
  save.lang = 1;
  save.birthYear = 2002;
  save.stars[1] = 3;
  save.best[1] = { seconds: 122.5, kills: 2 };
  save.endlessBest = 9.1;
  save.coins = 20;
  save.totals = { runs: 1, wins: 1, kills: 2, seconds: 122.5, byKind: { ...save.totals.byKind, top: 2 } };
  save.owned.uniforms.push('new');
  save.wearing.uniform = 'new';
  save.medals = { first: '2024-02-29', second: '2024-02-29T11:00:00Z' };
  save.daily = { lastDay: '2024-02-29', streakDay: 1, claims: 1, unsentDay: '2024-02-29' };
  save.seen = ['intro'];
  save.cloudVersion = 1;
  save.updatedAt = '2024-02-29T12:00:00+01:00';
  assert.deepEqual(validate(save, repairTime), save);
  const legacyEquipment: Save = {
    ...newSave(),
    owned: { uniforms: ['default'], guns: ['default'], helmets: ['default'] },
    wearing: { uniform: 'default', gun: 'default', helmet: 'default' },
  };
  for (const profile of [save, newSave(), legacyEquipment]) {
    assert.deepEqual(decodeSave(JSON.stringify(profile)), { kind: 'ok', save: profile });
  }
});

test('missing fields and malformed save values never reach the UI', () => {
  const save = newSave();
  for (const key of Object.keys(save)) {
    const decoded = decodeSave(JSON.stringify({ ...save, [key]: undefined }));
    if (key === 'marks' || key === 'shake' || key === 'comfort' || key === 'name') assert.deepEqual(decoded, { kind: 'ok', save });
    else assert.equal(decoded.kind, 'invalid', key);
  }
  for (const bad of [
    { playerId: 4 }, { lang: 3 }, { birthYear: 0 }, { birthYear: 2001.5 }, { blood: null },
    { sound: 1 }, { music: 'true' }, { vibrate: [] }, { adsPersonal: 'false' },
    { coins: -1 }, { coins: 0.1 }, { cloudVersion: Number.MAX_SAFE_INTEGER + 1 },
    { stars: { 1: 4 } }, { endlessBest: -0.1 }, { best: [] }, { best: { 0: { kills: 0, seconds: 0 } } },
    { best: { 1: { kills: -1, seconds: 1 } } }, { best: { 1: { kills: 2 } } },
    { totals: { ...save.totals, wins: 1 } }, { totals: { ...save.totals, seconds: -1 } },
    { totals: { ...save.totals, byKind: {} } },
    { totals: { ...save.totals, byKind: { ...save.totals.byKind, drone: '1' } } },
    { owned: { ...save.owned, guns: [42] } }, { wearing: { ...save.wearing, helmet: 'absent' } },
    { medals: { award: '2023-02-29' } }, { daily: { ...save.daily, claims: 0.5 } },
    { daily: { ...save.daily, lastDay: 'today' } }, { seen: [null] },
    { updatedAt: '2026-01-01' }, { updatedAt: '2026-01-01T33:00:00Z' },
  ]) assert.equal(decodeSave(JSON.stringify({ ...save, ...bad })).kind, 'invalid', JSON.stringify(bad));
  const huge = JSON.stringify(save).replace('"endlessBest":0', '"endlessBest":1e400');
  assert.equal(decodeSave(huge).kind, 'invalid');
});

test('save migrate: v2 identity', () => {
  const full = { ...newSave(), coins: 120, stars: { 3: 2 }, seen: ['intro'] };
  const { v, ...unversioned } = full;
  assert.equal(v, 2);
  assert.deepEqual(migrate(full), full);
  assert.deepEqual(migrate(unversioned), full);
  assert.ok(!('v' in unversioned));
  assert.equal(migrate({ ...full, v: 3 }), null);
  const storage = memoryStorage();
  storage.set(SAVE_KEY, JSON.stringify(unversioned));
  storage.set(BACKUP_KEY, JSON.stringify(newSave()));
  assert.deepEqual(loadSave(storage, full.updatedAt), { kind: 'ok', save: full });
});

test('save quota: keeps playing', () => {
  const memory = memoryStorage();
  let full = true;
  const storage = {
    get: memory.get,
    set(name: string, raw: string) {
      if (full) throw new Error('QuotaExceededError');
      memory.set(name, raw);
    },
  };
  const save = newSave();
  const write = (value: Save) => writeSave(storage, value, repairTime);
  const saver = createSaver(write, () => {});
  assert.deepEqual(write(save), { kind: 'failed' });
  assert.equal(save.updatedAt, newSave().updatedAt);
  saver.change({ ...save, coins: 12 });
  saver.flush();
  assert.equal(memory.get(SAVE_KEY), null);
  full = false;
  saver.flush();
  const first = memory.get(SAVE_KEY);
  assert.equal(JSON.parse(first!).coins, 12);
  full = true;
  saver.change({ ...save, coins: 14 });
  saver.flush();
  assert.equal(memory.get(SAVE_KEY), first);
  full = false;
  saver.change({ ...save, coins: 17 });
  saver.flush();
  assert.equal(memory.get(BACKUP_KEY), first);
  assert.equal(JSON.parse(memory.get(SAVE_KEY)!).coins, 17);
  const blocked = { ...storage, get(): never { throw new Error('NotAllowedError'); } };
  assert.equal(writeSave(blocked, save, repairTime).kind, 'failed');
});

test('save load: repaired profile is writable', () => {
  const storage = memoryStorage();
  for (const raw of ['{}', '{"v":1}', '{"unrecognized":true}']) {
    storage.set(SAVE_KEY, raw);
    assert.equal(loadSave(storage, repairTime).kind, 'reset');
    assert.equal(storage.get(SAVE_KEY), raw);
  }
  storage.set(SAVE_KEY, JSON.stringify({
    v: 1, playerId: '', stars: { 1: 3 }, coins: 17, best: { 1: { seconds: 90, kills: 5.9 } },
    medals: { old: '2025-03-03', broken: 'today' }, daily: { lastDay: 'tomorrow', claims: 3 },
    totals: { runs: 1, wins: 7, kills: 8, byKind: { top: 2.2 } },
    seen: ['guide.basic', ''], updatedAt: 'bad', cloudVersion: 1e24,
  }));
  const loaded = loadSave(storage, repairTime);
  assert.equal(loaded.kind, 'ok');
  if (loaded.kind !== 'ok') throw new Error('Partial save not recovered');
  const { save } = loaded;
  assert.equal(writeSave(storage, save, repairTime).kind, 'ok');
  assert.deepEqual(save.stars, { 1: 3 });
  assert.equal(save.coins, 17);
  assert.equal(save.best[1]?.kills, 5);
  assert.equal(save.totals.wins, 1);
  assert.deepEqual(save.medals, { old: '2025-03-03' });
  assert.deepEqual(save.seen, ['guide.basic']);
  assert.deepEqual(decodeSave(storage.get(SAVE_KEY)), { kind: 'ok', save });
});

test('save migrate: v1 gains default comfort', () => {
  const { comfort, ...legacy } = newSave();
  legacy.stars[4] = 3;
  legacy.owned.helmets.push('net');
  legacy.wearing.helmet = 'net';
  legacy.coins = 749;
  legacy.shake = false;
  const before = { ...legacy, v: 1 };
  const text = JSON.stringify(before);
  const save = migrate(before);
  assert.deepEqual(save, { ...legacy, v: 2, comfort });
  assert.deepEqual(importText(text, repairTime), { kind: 'ok', save });
  assert.equal(JSON.stringify(before), text);
  const storage = memoryStorage();
  storage.set(SAVE_KEY, text);
  assert.deepEqual(loadSave(storage, repairTime), { kind: 'ok', save });
  assert.ok(save);
  save.comfort.bigText = true;
  assert.equal(newSave().comfort.bigText, false);
  assert.deepEqual(writeSave(storage, save, repairTime), { kind: 'ok' });
  assert.equal(storage.get(BACKUP_KEY), text);
  assert.deepEqual(loadSave(storage, repairTime), { kind: 'ok', save: { ...save, updatedAt: repairTime } });
});

test('save comfort: bad fields fall back one by one', () => {
  const base = { ...newSave(), coins: 871, stars: { 2: 3 } };
  const all = { lessShake: true, leftPause: true, bigText: true, holdSkip: 'short', numbers: 'hindi' } as const;
  for (const key of Object.keys(all) as (keyof typeof all)[]) {
    const data = { ...base, comfort: { ...all, [key]: 'yes', obsolete: true } };
    const expected = { ...base, comfort: { ...all, [key]: base.comfort[key] } };
    assert.deepEqual(validate(data, repairTime), expected);
    assert.deepEqual(migrate(data), expected);
    assert.deepEqual(importText(JSON.stringify(data), repairTime), { kind: 'ok', save: expected });
  }
  for (const comfort of ['bad', null, [], 1, { bigText: 1, leftPause: {}, numbers: ['hindi'] }]) {
    const data = { ...base, comfort };
    assert.deepEqual(validate(data, repairTime), base);
    assert.deepEqual(migrate(data), base);
  }
  const mixed = { ...base, comfort: { ...all, holdSkip: 'long', numbers: 'latin' } };
  assert.deepEqual(migrate(mixed), mixed);
});
