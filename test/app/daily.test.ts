import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { buttonFor, createDailyController, dailyBoxes, dailyPulse, drawDailyScreen } from '../../src/app/daily-screen.ts';
import { claim, claimAndSave, claimToday, coinsForDay, DAILY_COINS, nextDay, statusFor, syncDaily } from '../../src/app/daily.ts';
import { decodeSave, loadSave, newSave, type Save } from '../../src/app/save.ts';
import { SCREENS } from '../../src/app/screens.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { todayIst } from '../../src/platform/clock.ts';
import { offlineNet, scriptedNet, type DailyNetResult } from '../../src/platform/net.ts';
import { memoryStorage } from '../../src/platform/storage.ts';
import type { Ctx } from '../../src/render/primitives.ts';

test('daily table: seven days, 100 up to 700', () => {
  const amounts = [100, 150, 200, 250, 300, 400, 700];
  assert.deepEqual(DAILY_COINS, amounts);
  for (const [index, coins] of amounts.entries()) assert.equal(coinsForDay(index + 1), coins);
  for (const day of [0, 8, -1, 1.5, Infinity, NaN]) assert.equal(coinsForDay(day), 100);
});

test('daily midnight: 18:29:59 and 18:30 UTC are different days', () => {
  const newYear = Date.UTC(2026, 11, 31, 18, 30);
  assert.equal(todayIst(newYear - 1000), '2026-12-31');
  assert.equal(todayIst(newYear - 1), '2026-12-31');
  assert.equal(todayIst(newYear), '2027-01-01');

  const leapMonthEnd = Date.UTC(2024, 1, 29, 18, 30);
  assert.equal(todayIst(leapMonthEnd - 1), '2024-02-29');
  assert.equal(todayIst(leapMonthEnd), '2024-03-01');
});

test('daily status: never claimed is ready', () => {
  const today = '2026-12-22';
  assert.deepEqual(statusFor({ lastDay: null, streakDay: 0 }, today), { kind: 'ready', day: 1, coins: 100 });
  assert.deepEqual(statusFor({ lastDay: today, streakDay: 5 }, today), { kind: 'claimed', day: 5 });
});

test('daily wrap: after day 7 comes day 1', () => {
  const completed = { lastDay: '2026-12-20', streakDay: 7 };
  assert.equal(nextDay(completed), 1);
  assert.deepEqual(statusFor(completed, '2026-12-20'), { kind: 'claimed', day: 7 });
  assert.deepEqual(statusFor(completed, '2026-12-21'), { kind: 'ready', day: 1, coins: 100 });
  assert.equal(nextDay({ lastDay: null, streakDay: 5 }), 1);
  assert.equal(nextDay({ lastDay: '2026-12-20', streakDay: 0 }), 1);
  assert.equal(nextDay({ lastDay: '2026-12-20', streakDay: 2 }), 3);
  assert.deepEqual(statusFor({ ...completed, streakDay: 2 }, '2026-12-21'), { kind: 'ready', day: 3, coins: 200 });
});

test('daily missed: ten days away gives the next day', () => {
  assert.deepEqual(statusFor({ lastDay: '2026-12-01', streakDay: 3 }, '2026-12-11'),
    { kind: 'ready', day: 4, coins: 250 });
  assert.deepEqual(statusFor({ lastDay: '2026-01-31', streakDay: 3 }, '2026-02-03'),
    { kind: 'ready', day: 4, coins: 250 });
});

test('daily back: an earlier date is refused', () => {
  const daily = { lastDay: '2026-12-01', streakDay: 6 };
  assert.deepEqual(statusFor(daily, '2026-11-30'), { kind: 'clockBack', lastDay: '2026-12-01' });
  assert.deepEqual(statusFor(daily, '2026-12-01'), { kind: 'claimed', day: 6 });
  assert.deepEqual(statusFor(daily, '2026-12-02'), { kind: 'ready', day: 7, coins: 700 });
});

test('daily claim: day 1 adds 100 coins', () => {
  const save = { ...newSave(), coins: 35 };
  const before = structuredClone(save);
  const today = '2026-12-22';
  const result = claim(save, today);
  assert.equal(result.kind, 'paid');
  if (result.kind !== 'paid') assert.fail('Claim was refused');
  assert.equal(result.day, 1);
  assert.equal(result.coins, 100);
  assert.deepEqual(result.save, {
    ...before, coins: 135, daily: { ...before.daily, lastDay: today, streakDay: 1, claims: 1 },
  });
  assert.notEqual(result.save, save);
  assert.notEqual(result.save.daily, save.daily);
  assert.deepEqual(save, before);

  const full = { ...save, coins: Number.MAX_SAFE_INTEGER };
  const blocked = claim(full, today);
  assert.equal(blocked.kind, 'refused');
  assert.equal(blocked.save, full);
  assert.equal(full.daily.lastDay, null);
});

test('daily double: the second claim pays nothing', () => {
  const first = claim(newSave(), '2026-12-22');
  assert.equal(first.kind, 'paid');
  if (first.kind !== 'paid') assert.fail('First claim was refused');

  const repeated = claim(first.save, '2026-12-22');
  assert.deepEqual(repeated, { kind: 'refused', save: first.save, status: { kind: 'claimed', day: 1 } });
  assert.equal(repeated.save, first.save);
  assert.equal(repeated.save.coins, 100);

  const next = claim(first.save, '2026-12-23');
  assert.equal(next.kind, 'paid');
  if (next.kind !== 'paid') assert.fail('Next claim was refused');
  assert.equal(next.day, 2);
  assert.equal(next.coins, 150);
  assert.equal(next.save.coins, 250);
  assert.equal(next.save.daily.claims, 2);
});

test('daily persist: a reload shows the claim', () => {
  const today = '2026-12-22';
  const now = '2026-12-22T12:00:00.000Z';
  const storage = memoryStorage();
  let writes = 0;
  const tracked = {
    get: storage.get,
    set(key: string, value: string) { writes++; storage.set(key, value); },
  };
  const save = newSave();
  save.coins = 10;
  Object.assign(save.daily, { lastDay: '2026-12-21', streakDay: 6, claims: 6 });
  const seventh = claimAndSave(tracked, save, today, now);
  assert.equal(seventh.kind, 'paid');
  if (seventh.kind !== 'paid') assert.fail('Seventh claim was not saved');
  assert.equal(seventh.coins, 700);
  assert.deepEqual(seventh.earned, ['roz_7']);
  assert.equal(seventh.save.coins, 910);
  assert.deepEqual(seventh.save.medals, { roz_7: today });
  assert.deepEqual(loadSave(tracked, now), { kind: 'ok', save: seventh.save });
  const beforeRefusal = writes;
  assert.equal(claimAndSave(tracked, seventh.save, today, now).kind, 'refused');
  assert.equal(writes, beforeRefusal);
  assert.equal(save.coins, 10);

  const nearingThirty = { ...seventh.save, daily: { ...seventh.save.daily, lastDay: '2026-12-21', streakDay: 1, claims: 29 } };
  const thirtieth = claimAndSave(memoryStorage(), nearingThirty, today, now);
  assert.equal(thirtieth.kind, 'paid');
  if (thirtieth.kind !== 'paid') assert.fail('Thirtieth claim was not saved');
  assert.deepEqual(thirtieth.earned, ['roz_30']);
  assert.equal(thirtieth.save.coins, 910 + 150 + 800);

  const broken = { get: () => null, set() { throw new Error('Storage unavailable'); } };
  assert.deepEqual(claimAndSave(broken, save, today, now), { kind: 'write-failed', save });
});

test('daily words: four keys in three languages', () => {
  for (const name of ['collect', 'done', 'clock', 'day']) {
    const key = `daily.${name}`;
    const row = STRINGS[key];
    assert.ok(row, key);
    assert.equal(row.length, 3, key);
    assert.ok(row.every(label => label.trim().length > 0 && label.length <= (name === 'clock' ? 48 : 24)));
    assert.match(row[1], /\p{Script=Devanagari}/u);
  }
  assert.match(STRINGS['daily.clock']?.[2] ?? '', /date.*correct/i);
});

test('daily boxes: seven boxes stay inside the list', () => {
  const area = SCREENS.find(screen => screen.id === 'daily')?.elements.find(element => element.kind === 'list');
  assert.ok(area);
  const boxes = dailyBoxes(area);
  assert.equal(boxes.length, 7);
  for (const box of boxes) {
    assert.ok(box.w > 0 && box.h > 0 && box.x >= area.x && box.y >= area.y);
    assert.ok(box.x + box.w <= area.x + area.w + 1e-9);
    assert.ok(box.y + box.h <= area.y + area.h + 1e-9);
  }
  const [first, second, third, middle, , , last] = boxes;
  assert.ok(first && second && third && middle && last);
  assert.equal(first.y, third.y);
  assert.ok(last.y > middle.y);
  const horizontalGap = second.x - first.x - first.w;
  assert.ok(horizontalGap > 0);
  assert.ok(Math.abs(horizontalGap - (third.x - second.x - second.w)) < 1e-9);
  assert.ok(Math.abs(horizontalGap - (middle.y - first.y - first.h)) < 1e-9);
  assert.equal(last.x, area.x);
  assert.equal(last.w, area.w);
  assert.deepEqual(dailyBoxes({ ...area, w: 0 }), []);
});

test('daily screen: shows each reward and keeps day 7 ticked until tomorrow', () => {
  const save = newSave();
  Object.assign(save.daily, { lastDay: '2026-12-22', streakDay: 7, claims: 7 });
  const c = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  const labels: string[] = [];
  c.fillText = label => { labels.push(label); };
  const t = (key: string) => STRINGS[key]?.[2] ?? key;
  drawDailyScreen(c, save, '2026-12-22', t);
  assert.ok(labels.includes('Daily Reward') && labels.includes('Back'));
  for (const [i, coins] of DAILY_COINS.entries()) {
    assert.ok(labels.includes(`Day ${i + 1}`));
    assert.ok(labels.includes(`${coins} Coins`));
  }
  assert.equal(labels.filter(label => label === '✓').length, 7);
  labels.length = 0;
  drawDailyScreen(c, save, '2026-12-23', t);
  assert.equal(labels.filter(label => label === '✓').length, 0);
});

test('daily pulse: only the ready box draws above the others', () => {
  assert.equal(dailyPulse(0), 1);
  assert.equal(dailyPulse(500), 1.06);
  assert.equal(dailyPulse(1000), 1);

  const save = newSave();
  const c = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  const labels: string[] = [];
  c.fillText = label => { labels.push(label); };
  const t = (key: string) => STRINGS[key]?.[2] ?? key;
  drawDailyScreen(c, save, '2026-12-23', t, 500);
  assert.deepEqual(labels.filter(label => label.startsWith('Day ')),
    ['Day 2', 'Day 3', 'Day 4', 'Day 5', 'Day 6', 'Day 7', 'Day 1']);
});

test('daily button: claimed status disables collect', () => {
  const ready = { kind: 'ready', day: 1, coins: 100 } as const;
  assert.deepEqual(buttonFor(ready, false), { label: 'daily.collect', enabled: true });
  assert.deepEqual(buttonFor(ready, true), { label: 'daily.collect', enabled: false });
  assert.deepEqual(buttonFor({ kind: 'claimed', day: 1 }, false), { label: 'daily.done', enabled: false });
  assert.deepEqual(buttonFor({ kind: 'clockBack', lastDay: '2026-12-22' }, false),
    { label: 'daily.clock', enabled: false });
});

test('daily controller: collecting uses the date at the tap', () => {
  let today = '2026-12-22';
  let save = newSave();
  const writes: { next: Save; day: string }[] = [];
  const cues: string[] = [];
  const controller = createDailyController({
    getSave: () => save, today: () => today, t: key => key,
    write(next, day) { writes.push({ next, day }); save = next; return { kind: 'ok' }; },
    routeSound: sound => { cues.push(sound); },
    invalidate() {},
  });
  controller.enter();
  today = '2026-12-23';
  assert.deepEqual(controller.action('daily.collect'), { kind: 'stay' });
  assert.equal(writes[0]?.day, today);
  assert.equal(save.daily.lastDay, today);
  assert.equal(save.coins, 100);
  assert.equal(buttonFor(statusFor(save.daily, today), false).label, 'daily.done');
  controller.action('daily.collect');
  assert.equal(writes.length, 1);
  assert.deepEqual(cues, ['coin']);
  assert.deepEqual(controller.action('menu.back'), { kind: 'pop' });
});

test('daily net: the offline fake answers offline', async () => {
  assert.deepEqual(await offlineNet.claimDaily(), { kind: 'offline' });
  assert.deepEqual(await scriptedNet().claimDaily(), { kind: 'offline' });
  const paid = scriptedNet({ claimDaily: { kind: 'paid', coins: 150 } });
  assert.deepEqual(await paid.claimDaily(), { kind: 'paid', coins: 150 });
  assert.deepEqual(paid.calls, [{ name: 'claimDaily', args: [] }]);
  const already = scriptedNet({ claimDaily: { kind: 'already' } });
  assert.deepEqual(await already.claimDaily(), { kind: 'already' });
});

test('daily online: the server amount wins', async () => {
  const today = '2026-12-22';
  const save = { ...newSave(), coins: 25 };
  const paidNet = scriptedNet({ claimDaily: { kind: 'paid', coins: 400 } });
  const paid = await claimToday(save, today, paidNet);
  assert.equal(paid.kind, 'paid');
  if (paid.kind !== 'paid') assert.fail('Server claim was refused');
  assert.equal(paid.day, 6);
  assert.equal(paid.coins, 400);
  assert.equal(paid.save.coins, 425);
  assert.equal(paid.save.daily.streakDay, 6);

  assert.equal((await claimToday(paid.save, today, paidNet)).kind, 'refused');
  assert.equal(paidNet.calls.length, 1);
  const offline = await claimToday(save, today, offlineNet);
  assert.equal(offline.kind, 'paid');
  if (offline.kind !== 'paid') assert.fail('Offline claim was refused');
  assert.equal(offline.day, 1);
  assert.equal(offline.save.coins, 125);

  const unexpected = scriptedNet({ claimDaily: { kind: 'paid', coins: 123 } });
  const refused = await claimToday(save, today, unexpected);
  assert.equal(refused.kind, 'refused');
  assert.equal(refused.save, save);
});

test('daily slow: falls back after the timeout', async () => {
  let reply: (answer: DailyNetResult) => void = () => assert.fail('Claim was not requested');
  let expire: () => void = () => assert.fail('Timeout was not scheduled');
  const net = {
    claimDaily: () => new Promise<DailyNetResult>(resolve => { reply = resolve; }),
  };
  const sleep = (ms: number) => new Promise<void>(resolve => {
    assert.equal(ms, 3000);
    expire = resolve;
  });

  const save = newSave();
  const today = '2026-12-22';
  const waiting = claimToday(save, today, net, sleep);
  expire();
  const paid = await waiting;
  assert.equal(paid.kind, 'paid');
  assert.equal(paid.save.coins, 100);
  reply({ kind: 'paid', coins: 700 });
  await Promise.resolve();
  assert.equal(paid.save.coins, 100);
  assert.equal(save.coins, 0);

  const unavailable = { claimDaily: async () => { throw new Error('Network unavailable'); } };
  const refusedRequest = await claimToday(save, today, unavailable, () => new Promise(() => {}));
  assert.equal(refusedRequest.kind, 'paid');
  assert.equal(refusedRequest.save.coins, 100);
});

test('daily already: no coins and today is marked', async () => {
  const save = newSave();
  save.coins = 175;
  Object.assign(save.daily, { lastDay: '2026-12-21', streakDay: 3, claims: 3 });
  const before = structuredClone(save);
  const today = '2026-12-22';
  const net = scriptedNet({ claimDaily: { kind: 'already' } });
  const reconciled = await claimToday(save, today, net);
  assert.equal(reconciled.kind, 'refused');
  if (reconciled.kind !== 'refused') assert.fail('An already-paid receipt must not pay again');
  assert.notEqual(reconciled.save, save);
  assert.deepEqual(reconciled.save, { ...before, daily: { ...before.daily, lastDay: today } });
  assert.deepEqual(reconciled.status, { kind: 'claimed', day: 3 });
  assert.deepEqual(save, before);
  assert.equal((await claimToday(reconciled.save, today, net)).kind, 'refused');
  assert.equal(net.calls.length, 1);
});

test('daily unsent: old saves load with null', () => {
  const fresh = newSave();
  assert.equal(fresh.daily.unsentDay, null);
  const { unsentDay: _unsentDay, ...oldDaily } = fresh.daily;
  const before = { ...fresh, daily: { ...oldDaily, lastDay: '2026-12-21', claims: 6, streakDay: 6 } };
  const old = decodeSave(JSON.stringify(before));
  assert.equal(old.kind, 'ok');
  if (old.kind !== 'ok') assert.fail('Older v2 save did not load');
  assert.equal(old.save.v, 2);
  assert.deepEqual(old.save.daily, { ...before.daily, unsentDay: null });

  for (const [unsentDay, expected] of [['2026-12-22', '2026-12-22'], ['2026-02-30', null], [42, null]]) {
    const loaded = decodeSave(JSON.stringify({ ...fresh, daily: { ...fresh.daily, unsentDay } }));
    assert.equal(loaded.kind, 'ok');
    if (loaded.kind !== 'ok') assert.fail('Save did not load');
    assert.equal(loaded.save.daily.unsentDay, expected);
  }
  const docs = readFileSync(new URL('../../docs/SAVE_FORMAT.md', import.meta.url), 'utf8');
  assert.match(docs, /unsentDay: string \| null/);
});

test('daily sync: reconnect adds no coins', async () => {
  const today = '2026-12-22';
  const offline = await claimToday(newSave(), today, offlineNet);
  assert.equal(offline.kind, 'paid');
  if (offline.kind !== 'paid') assert.fail('Offline claim not paid');
  const paid = offline.save;
  assert.equal(paid.coins, 100);
  assert.equal(paid.daily.unsentDay, today);
  assert.equal(await syncDaily(paid, today, offlineNet), paid);

  for (const answer of [{ kind: 'paid', coins: 700 }, { kind: 'already' }] as const) {
    const net = scriptedNet({ claimDaily: answer });
    const synced = await syncDaily(paid, today, net);
    assert.deepEqual(synced, { ...paid, daily: { ...paid.daily, unsentDay: null } });
    assert.equal(net.calls.length, 1);
    assert.equal(await syncDaily(synced, today, net), synced);
    assert.equal(net.calls.length, 1);
  }

  const noRequest = scriptedNet({ claimDaily: { kind: 'paid', coins: 400 } });
  assert.equal(await syncDaily(paid, '2026-12-21', noRequest), paid);
  const expired = await syncDaily(paid, '2026-12-23', noRequest);
  assert.deepEqual(expired, { ...paid, daily: { ...paid.daily, unsentDay: null } });
  assert.equal(noRequest.calls.length, 0);
  assert.equal(paid.daily.unsentDay, today);

  for (const answer of [{ kind: 'paid', coins: 700 }, { kind: 'already' }] as const) {
    const result = await claimToday(paid, '2026-12-23', scriptedNet({ claimDaily: answer }));
    assert.equal(result.save.daily.unsentDay, null);
  }
});

test('daily wiring: screen claims online and startup plus reconnect synchronize pending days', () => {
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  const screen = readFileSync(new URL('../../src/app/daily-screen.ts', import.meta.url), 'utf8');
  assert.match(screen, /await claimToday\(before, day, net\)/);
  assert.match(main, /daily: createDailyController\(\{\s+net: offlineNet/);
  assert.match(main, /paid \? awardClaim\(next, today\)[^]*?persistDaily\(before, result\.save\)/);
  assert.match(main, /await syncDaily\(before, systemClock\(\)\.today\(\), offlineNet\)/);
  assert.match(main, /void reconnectDaily\(\);\s+window\.addEventListener\('online', reconnectDaily\)/);
});
