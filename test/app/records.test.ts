import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import banned from '../../design/bad_words.json' with { type: 'json' };
import { test } from 'node:test';
import { memoryStorage } from '../../src/platform/storage.ts';
import { type BoardResult, offlineNet, scriptedNet } from '../../src/platform/net.ts';
import {
  BOARD_CHOICES, BOARD_TABS, boardLoader, boardQuery, campaignRecords, checkPlayerName, endlessRecords,
  formatBoardTime, formatKills, formatPlayTime, formatValue, killBreakdown, lifetimeRecords, loadBoard,
  newChoices, ownRow, ownValue, readCache, renamePlayer, step, writeCache,
} from '../../src/app/records.ts';
import {
  checkName, decodeSave, importText, loadSave, migrate, newSave, type Save, validate, writeSave,
} from '../../src/app/save.ts';
import { ENDLESS, MISSIONS } from '../../src/core/data/missions.ts';

test('records: campaign starts with zero progress and unknown personal records', () => {
  const view = campaignRecords(newSave());
  assert.deepEqual(
    { stars: view.stars, missionsWon: view.missionsWon, maxStars: view.maxStars, missionCount: view.missionCount },
    { stars: 0, missionsWon: 0, maxStars: 60, missionCount: 20 },
  );
  assert.deepEqual(view.chapters.map(({ part, missionsWon, missionCount }) => ({ part, missionsWon, missionCount })), [
    { part: 1, missionsWon: 0, missionCount: 10 },
    { part: 2, missionsWon: 0, missionCount: 10 },
  ]);
  assert.deepEqual(view.chapters[0]?.missions.slice(0, 2), [
    { id: 1, stars: 0, unlocked: true, bestSeconds: null, bestKills: null },
    { id: 2, stars: 0, unlocked: false, bestSeconds: null, bestKills: null },
  ]);
});

test('records: campaign preserves migrated stars and excludes out-of-range ids', () => {
  const save = migrate({ stars: { 1: 1, 2: 2, 10: 3, [ENDLESS.id]: 2, 70: 3 }, blood: true, lang: 0 });
  assert.ok(save);
  const view = campaignRecords(save);
  assert.equal(view.stars, 6);
  assert.equal(view.missionsWon, 3);
  assert.deepEqual(view.chapters[0]?.missions[1], {
    id: 2, stars: 2, unlocked: true, bestSeconds: null, bestKills: null,
  });
  assert.equal(view.chapters[1]?.missions[0]?.unlocked, true);
  assert.ok(view.chapters.flatMap(({ missions }) => missions).every(({ id }) => id < ENDLESS.id));
});

test('records: campaign counts full chapters and distinguishes unknown time from zero kills', () => {
  const save = newSave();
  for (const { id } of MISSIONS) save.stars[id] = 3;
  save.best[1] = { seconds: 180, kills: 30 };
  save.best[2] = { seconds: 0, kills: 0 };
  const view = campaignRecords(save);
  assert.equal(view.stars, view.maxStars);
  assert.equal(view.missionsWon, view.missionCount);
  for (const { stars, maxStars, missionsWon, missionCount } of view.chapters) {
    assert.equal(stars, maxStars);
    assert.equal(missionsWon, missionCount);
  }
  assert.deepEqual(view.chapters[0]?.missions.slice(0, 2), [
    { id: 1, stars: 3, unlocked: true, bestSeconds: 180, bestKills: 30 },
    { id: 2, stars: 3, unlocked: true, bestSeconds: null, bestKills: 0 },
  ]);
});

test('records: lifetime leaves time and win rate unknown without recorded attempts', () => {
  const save = migrate({ stars: { 1: 3 }, blood: true, lang: 0 });
  assert.ok(save);
  assert.deepEqual(lifetimeRecords(save), { runs: 0, wins: 0, kills: 0, seconds: null, winPercent: null });
});

test('records: lifetime preserves recorded counts and rounds mixed win rates', () => {
  const save = newSave();
  Object.assign(save.totals, { runs: 3, wins: 2, kills: 37, seconds: 100.5 });
  assert.deepEqual(lifetimeRecords(save), { runs: 3, wins: 2, kills: 37, seconds: 100.5, winPercent: 67 });

  Object.assign(save.totals, { runs: 1, wins: 0, kills: 0, seconds: 0 });
  assert.deepEqual(lifetimeRecords(save), { runs: 1, wins: 0, kills: 0, seconds: 0, winPercent: 0 });
});

test('records: lifetime preserves exact counts even when rounded win rates reach the endpoints', () => {
  const save = newSave();
  save.totals.runs = 1000;
  save.totals.wins = 1;
  assert.deepEqual(lifetimeRecords(save), { runs: 1000, wins: 1, kills: 0, seconds: 0, winPercent: 0 });
  save.totals.wins = 999;
  assert.deepEqual(lifetimeRecords(save), { runs: 1000, wins: 999, kills: 0, seconds: 0, winPercent: 100 });
  save.totals.wins = 1000;
  assert.equal(lifetimeRecords(save).winPercent, 100);
});

test('records: duration distinguishes unknown time from zero and keeps whole elapsed seconds', () => {
  assert.equal(formatPlayTime(null), null);
  assert.equal(formatPlayTime(0), '0:00');
  assert.equal(formatPlayTime(5.9), '0:05');
  assert.equal(formatPlayTime(59.9), '0:59');
  assert.equal(formatPlayTime(60), '1:00');
});

test('records: duration switches to hours and handles multiple days without wrapping', () => {
  assert.equal(formatPlayTime(3599.9), '59:59');
  assert.equal(formatPlayTime(3600), '1:00:00');
  assert.equal(formatPlayTime(3661), '1:01:01');
  assert.equal(formatPlayTime(5 * 86400 + 65), '120:01:05');
});

test('records: breakdown returns every tracked kind in game order despite ties and zeros', () => {
  const save = newSave();
  save.totals.byKind = { boss: 0, drone: 5, top: 0, sniper: 14, bunker: 5, bhaari: 0, tez: 0, sipahi: 150000 };
  assert.deepEqual(killBreakdown(save), [
    { kind: 'sipahi', kills: 150000 },
    { kind: 'tez', kills: 0 },
    { kind: 'bhaari', kills: 0 },
    { kind: 'bunker', kills: 5 },
    { kind: 'sniper', kills: 14 },
    { kind: 'top', kills: 0 },
    { kind: 'drone', kills: 5 },
    { kind: 'boss', kills: 0 },
  ]);
});

test('records: Endless distinguishes locked mode from an unlocked mode with no recorded attempt', () => {
  const save = newSave();
  save.stars[1] = 3;
  save.stars[20] = 3;
  assert.deepEqual(endlessRecords(save), { unlocked: false, bestSeconds: null });

  save.stars[10] = 1;
  assert.deepEqual(endlessRecords(save), { unlocked: true, bestSeconds: null });
});

test('records: Endless displays its separate best, including runs over an hour', () => {
  const save = newSave();
  save.stars[10] = 2;
  save.endlessBest = 3899.75;
  save.best[ENDLESS.id] = { seconds: 100, kills: 20 };
  save.totals.seconds = 9000;
  const endless = endlessRecords(save);
  assert.deepEqual(endless, { unlocked: true, bestSeconds: 3899.75 });
  assert.equal(formatPlayTime(endless.bestSeconds), '1:04:59');
});

test('records tabs: time and kills lists match the design', () => {
  assert.deepEqual(BOARD_TABS, ['time', 'kills', 'endless', 'stars']);
  assert.deepEqual(BOARD_CHOICES.time, [2,3,4,9,10,12,13,14,17,19,20]);
  assert.deepEqual(BOARD_CHOICES.kills, [1,5,6,7,8,11,15,16,18]);
  assert.deepEqual(BOARD_CHOICES.endless, ['week', 'all']);
  assert.deepEqual(BOARD_CHOICES.stars, [0]);
});

test('records query: the week starts on Monday in IST', () => {
  const sunday = '2027-01-03';
  assert.deepEqual(boardQuery('endless', 'week', sunday), { board: 'endless_week', mission: 21, week: '2026-12-28' });
  assert.equal(boardQuery('endless', 'week', '2027-01-04').week, '2027-01-04');
  const week = '1970-01-05';
  assert.deepEqual(boardQuery('endless', 'all', sunday), { board: 'endless', mission: 21, week });
  assert.deepEqual(boardQuery('stars', 0, sunday), { board: 'stars', mission: 0, week });
  assert.deepEqual(boardQuery('time', 9, sunday), { board: 'time', mission: 9, week });
  assert.deepEqual(boardQuery('kills', 1, sunday), { board: 'kills', mission: 1, week });
});

test('records time: 0, 59.96, 75.4 and 3600 seconds', () => {
  assert.deepEqual([0, 59.96, 75.4, 3600].map(formatBoardTime), ['0:00.0', '1:00.0', '1:15.4', '60:00.0']);
  assert.equal(formatBoardTime('75.4'), '1:15.4');
});

test('records kills: 999, 1000 and 123456 are grouped', () => {
  assert.deepEqual([999, 1000, 123456, 123456789].map(formatKills), ['999', '1,000', '1,23,456', '12,34,56,789']);
  assert.equal(formatValue('kills', '123456'), '1,23,456');
  assert.equal(formatValue('stars', '45'), '45/60');
  assert.equal(formatValue('endless', '77'), '1:17.0');
  assert.equal(formatValue('time', 5), '0:05.0');
});

test('records net: the offline fake reports failure', async () => {
  const query = boardQuery('time', 2, '2026-01-01');
  assert.deepEqual(await offlineNet.board(query), { kind: 'fail' });
  const net = scriptedNet();
  assert.deepEqual(await net.board(query), { kind: 'fail' });
  assert.deepEqual(net.calls, [{ name: 'board', args: [{ ...query, limit: 50 }] }]);
});

test('records cache: a written list reads back with its time', () => {
  const store = memoryStorage(), key = 'sher-choti-boards-v1';
  const rows = [{ place: 1, name: 'Fauji', value: 64, playerId: 'private' }];
  const first = boardQuery('time', 2, '2026-07-07');
  store.set(key, '{');
  assert.equal(readCache(store, first), undefined);
  writeCache(store, first, rows, 100);
  assert.deepEqual(readCache(store, first), { rows: [{ place: 1, name: 'Fauji', value: 64 }], time: 100 });
  assert.ok(!store.get(key)?.includes('private'));
  assert.equal(readCache(store, boardQuery('time', 3, '2026-07-07')), undefined);
  writeCache(store, first, [], 101);
  assert.deepEqual(readCache(store, first), { rows: [], time: 101 });
  for (let i = 0; i < 30; i++) {
    const day = new Date(Date.UTC(2026, 0, 5 + 7*i)).toISOString().slice(0,10);
    writeCache(store, boardQuery('endless', 'week', day), rows, 102+i);
  }
  assert.equal(readCache(store, first), undefined);
  assert.equal(readCache(store, boardQuery('endless', 'week', '2026-01-11'))?.time, 102);
  assert.equal(readCache(store, boardQuery('endless', 'week', '2026-01-12'))?.time, 103);
});

test('records load: fresh rows are cached', async () => {
  const store = memoryStorage(), query = boardQuery('kills', 1, '2026-08-01');
  const rows = Array.from({ length: 53 }, (_, i) => ({ place: i + 1, name: 'Player ' + i, value: 87 - i }));
  const net = scriptedNet({ board: { kind: 'ok', rows } });
  const view = await loadBoard(query, net, store, 123);
  assert.deepEqual(net.calls, [{ name: 'board', args: [{ ...query, limit: 50 }] }]);
  assert.deepEqual(view, { source: 'fresh', rows: rows.slice(0, 50), time: 123 });
  assert.deepEqual(readCache(store, query), { rows: view.rows, time: 123 });
  const full = { get: store.get, set() { throw new Error('quota'); } };
  assert.equal((await loadBoard(query, net, full, 124)).source, 'fresh');
  assert.equal(readCache(store, query)?.time, 123);
});

test('records offline: a failed net call shows the cached list', async () => {
  const store = memoryStorage(), query = boardQuery('endless', 'week', '2026-01-07');
  const rows = [{ place: 3, name: 'Fauji', value: 203 }];
  const down = { async board(): Promise<never> { throw new Error('offline'); } };
  assert.deepEqual(await loadBoard(query, down, store, 123), { source: 'none', rows: [], time: null });
  writeCache(store, query, rows, 123);
  const broken = scriptedNet({ board: { kind: 'ok', rows: [{ place: 0, name: '', value: NaN }] } });
  for (const net of [offlineNet, down, broken]) {
    assert.deepEqual(await loadBoard(query, net, store, 555), { source: 'cached', rows, time: 123 });
  }
  const denied = { ...store, get(): never { throw new Error('denied'); } };
  assert.equal((await loadBoard(query, down, denied, 555)).source, 'none');
  assert.deepEqual(readCache(store, query), { rows, time: 123 });
});

test('records picker: next wraps to the first mission', () => {
  const choices = newChoices();
  assert.deepEqual({ ...choices }, { time: 2, kills: 1, endless: 'week', stars: 0 });
  choices.time = step('time', choices.time, -1);
  assert.equal(choices.time, 20);
  assert.equal(step('time', choices.time, 1), 2);
  choices.kills = step('kills', choices.kills, 1);
  assert.equal(choices.kills, 5);
  assert.equal(step('kills', 5, -1), 1);
  choices.endless = step('endless', choices.endless, 1);
  assert.equal(step('endless', choices.endless, 1), 'week');
  choices.stars = step('stars', 0, -1);
  assert.deepEqual(choices, { time: 20, kills: 5, endless: 'all', stars: 0 });
  assert.equal(newChoices().time, 2);
});

test('records own: an unwon mission has no time', () => {
  const save = newSave();
  save.best[2] = { seconds: 75.4, kills: 9 };
  assert.equal(ownValue(save, 'time', 2), null);
  assert.equal(ownValue(save, 'kills', 1), null);
  save.best[1] = { seconds: 0, kills: 0 };
  assert.equal(ownValue(save, 'kills', 1), 0);
  save.best[1].kills = 126;
  save.stars = { 1: 2, 2: 3, 21: 3 };
  save.endlessBest = 302;
  assert.equal(ownValue(save, 'time', 2), 75.4);
  assert.equal(ownValue(save, 'kills', 1), 126);
  assert.equal(ownValue(save, 'endless', 'week'), null);
  assert.equal(ownValue(save, 'endless', 'all'), 302);
  assert.equal(ownValue(save, 'stars', 0), 5);
});

test('records rank: a matching name and value gives the place', () => {
  const rows = [
    { place: 1, name: 'Fauji', value: 315 },
    { place: 3, name: 'Scout', value: 290 },
    { place: 3, name: 'Fauji', value: 290 },
  ];
  assert.deepEqual(ownRow(rows, 'Fauji', 290), rows[2]);
  assert.deepEqual(ownRow(rows, 'Fauji', null), { place: null, name: 'Fauji', value: null });
  assert.deepEqual(ownRow(rows, 'Fauji', 0), { place: null, name: 'Fauji', value: 0 });
  assert.equal(ownRow(rows, 'Scout', 315).place, null);
});

test('records stale: an older answer is dropped', async () => {
  const pending: ((reply: BoardResult) => void)[] = [];
  const net = { board: () => new Promise<BoardResult>(resolve => pending.push(resolve)) };
  const store = memoryStorage(), loader = boardLoader(net, store);
  const time = boardQuery('time', 3, ''), kills = boardQuery('kills', 1, '');
  const old = [{ place: 1, name: 'Fauji', value: 10 }];
  const latest = [{ place: 2, name: 'Scout', value: 30 }];
  writeCache(store, time, old, 1);
  const first = loader.open(time, 2);
  assert.deepEqual(loader.view, { source: 'cached', rows: old, time: 1 });
  const second = loader.open(kills, 3);
  assert.deepEqual(loader.view, { source: 'loading', rows: [], time: null });
  const third = loader.open(time, 4);
  assert.equal(pending.length, 3);
  pending[2]!({ kind: 'ok', rows: latest });
  await third;
  pending[0]!({ kind: 'ok', rows: old });
  pending[1]!({ kind: 'ok', rows: [] });
  await Promise.all([first, second]);
  assert.deepEqual(loader.view, { source: 'fresh', rows: latest, time: 4 });
  assert.deepEqual(readCache(store, time), { rows: latest, time: 4 });
  const closing = loader.open(kills, 5);
  loader.close();
  pending[3]!({ kind: 'ok', rows: old });
  await closing;
  assert.deepEqual(loader.view, { source: 'none', rows: [], time: null });
  assert.equal(readCache(store, kills), undefined);
});

test('records name: 2 and 17 characters are refused', () => {
  assert.deepEqual(checkName(' ab '), { kind: 'length' });
  assert.deepEqual(checkName('a'.repeat(17)), { kind: 'length' });
  assert.deepEqual(checkName('  Red   Fox  '), { kind: 'ok', name: 'Red Fox' });
  assert.deepEqual(checkName('🗻'.repeat(16)), { kind: 'ok', name: '🗻'.repeat(16) });
  assert.deepEqual(checkName('🗻🗻'), { kind: 'length' });
  const save = newSave();
  assert.equal(save.name, 'Fauji');
  save.coins = 531;
  save.stars[7] = 2;
  for (const name of [undefined, 'A', 42, 'x'.repeat(17)]) {
    const old = { ...save, name };
    assert.deepEqual(validate(old, save.updatedAt), save);
    assert.deepEqual(decodeSave(JSON.stringify(old)), { kind: 'ok', save });
    assert.deepEqual(importText(JSON.stringify(old), save.updatedAt), { kind: 'ok', save });
  }
  const doc = readFileSync(new URL('../../docs/SAVE_FORMAT.md', import.meta.url), 'utf8');
  assert.match(doc, /name: string;.*Fauji/);
});

test('records words: a listed word with spaces is refused', () => {
  for (const word of banned) {
    assert.equal(word, word.toLowerCase());
    assert.ok(Array.from(word).length >= 4);
    assert.deepEqual(checkPlayerName(word), { kind: 'notAllowed' });
  }
  assert.deepEqual(checkPlayerName('A d-M.I n'), { kind: 'notAllowed' });
  assert.deepEqual(checkPlayerName('XＡＤＭＩＮ2'), { kind: 'notAllowed' });
  assert.deepEqual(checkPlayerName('a\u200bdmin'), { kind: 'notAllowed' });
  assert.deepEqual(checkPlayerName('ab'), { kind: 'length' });
  assert.deepEqual(checkPlayerName('  Snow   Fox  '), { kind: 'ok', name: 'Snow Fox' });
  assert.deepEqual(checkPlayerName('पहाड़ी'), { kind: 'ok', name: 'पहाड़ी' });
});

test('records import: refused names fall back without changing progress', () => {
  const save = newSave();
  save.stars[17] = 3;
  save.coins = 817;
  save.owned.uniforms.push('snow');
  for (const name of ['aD-min', 'A\u202eBC', 'X\u0000Y']) {
    const old = { ...save, name };
    assert.deepEqual(validate(old, save.updatedAt), save);
    assert.deepEqual(importText(JSON.stringify(old), save.updatedAt), { kind: 'ok', save });
    assert.deepEqual(decodeSave(JSON.stringify(old)), { kind: 'ok', save });
  }
});

test('records rename: the accepted name reaches the fake net', async () => {
  const now = '2026-02-04T12:00:00.000Z', storage = memoryStorage(), save = newSave();
  const net = scriptedNet({ setName: { kind: 'ok' } });
  let reloads = 0, writes = 0;
  const reload = () => { reloads++; };
  const persist = (next: Save) => {
    writes++;
    assert.equal(net.calls.length, 0, 'write before offering the name');
    return writeSave(storage, next, now).kind === 'ok';
  };
  assert.equal(renamePlayer(save, 'Admin', persist, net, reload).kind, 'notAllowed');
  assert.equal(renamePlayer(save, 'ab', persist, net, reload).kind, 'length');
  assert.equal(renamePlayer(save, 'Scout', () => false, net, reload).kind, 'failed');
  assert.equal(writes, 0);
  assert.deepEqual(net.calls, []);
  const result = renamePlayer(save, ' Snow  Fox ', persist, net, reload);
  assert.equal(result.kind, 'ok');
  assert.equal(writes, 1);
  assert.equal(save.name, 'Fauji');
  assert.equal(result.save.name, 'Snow Fox');
  assert.deepEqual(loadSave(storage, now), result);
  assert.deepEqual(net.calls, [{ name: 'setName', args: ['Snow Fox'] }]);
  assert.equal(reloads, 0);
  await new Promise<void>(resolve => setImmediate(resolve));
  assert.equal(reloads, 1);

  const rejected = { async setName(): Promise<never> { throw new Error('offline'); } };
  assert.deepEqual(await offlineNet.setName('Scout'), { kind: 'fail' });
  for (const down of [offlineNet, rejected]) {
    const local = renamePlayer(save, 'Scout', next => writeSave(storage, next, now).kind === 'ok', down, reload);
    assert.equal(local.kind, 'ok');
    assert.equal(local.save.name, 'Scout');
    assert.deepEqual(loadSave(storage, now), local);
  }
  await new Promise<void>(resolve => setImmediate(resolve));
  assert.equal(reloads, 1);
});
