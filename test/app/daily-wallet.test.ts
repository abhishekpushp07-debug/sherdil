import assert from 'node:assert/strict';
import { test } from 'node:test';
import { watchIstDay } from '../../src/platform/clock.ts';
import { newSave } from '../../src/app/save.ts';
import { claim } from '../../src/app/daily.ts';
import { createDailyController, drawDailyScreen } from '../../src/app/daily-screen.ts';
import { tr } from '../../src/core/data/strings.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('daily wallet: show the resulting balance in all three languages', () => {
  const seed = { ...newSave(), coins: 950 };
  const { c } = fakeCanvas();
  const words: string[] = [];
  c.fillText = value => words.push(value);
  for (const lang of [0, 1, 2] as const) {
    const t = tr(lang), today = '2026-12-22';
    drawDailyScreen(c, seed, today, t, 0);
    assert.ok(words.includes(t('reward.coins') + ' 950'));
    const result = claim(seed, today);
    drawDailyScreen(c, result.save, today, t, 0);
    assert.ok(words.includes(t('reward.coins') + ' 1,050'));
    assert.equal(c.getTransform().isIdentity, true);
  }
});

test('daily midnight: update once in India and recheck the date on return', () => {
  let now = Date.parse('2026-12-31T18:29:59.500Z');
  let due = 0, changes = 0;
  let wake: () => void = () => assert.fail();
  const day = watchIstDay(() => changes++, () => now, (fn, ms) => {
    assert.equal(due, 0);
    due = ms;
    wake = fn;
    return () => { due = 0; };
  });
  assert.equal(due, 500);
  now += 500;
  wake();
  assert.equal(changes, 1);
  assert.equal(due, 86_400_000);
  day.pause();
  assert.equal(due, 0);
  now += 4 * 86_400_000 + 100;
  day.refresh();
  day.refresh();
  assert.equal(changes, 2);
  assert.equal(due, 86_399_900);
  day.pause();
});

test('daily wallet: refused storage shows a warning, keeps the reward and allows retry', () => {
  let save = newSave(), full = true, sounds = 0;
  const { c } = fakeCanvas();
  const words: string[] = [], t = tr(2);
  c.fillText = value => words.push(value);
  const controller = createDailyController({
    today: () => '2026-12-29', getSave: () => save, t,
    write(next) {
      if (full) return { kind: 'failed' };
      save = next;
      return { kind: 'ok' };
    },
    routeSound() { sounds++; }, invalidate() {},
  });
  controller.enter();
  controller.action('daily.collect');
  controller.draw!(c, 0);
  assert.ok(words.includes(t('save.unavailable')));
  assert.equal(save.daily.lastDay, null);
  assert.equal(sounds, 0);
  full = false;
  words.length = 0;
  controller.action('daily.collect');
  controller.draw!(c, 10);
  assert.ok(!words.includes(t('save.unavailable')));
  assert.equal(sounds, 1);
  assert.equal(save.coins, 100);
});

test('daily request: one in flight and the amount lands after the response', async () => {
  let live = newSave(), calls = 0, writes = 0, sounds = 0;
  let release!: () => void;
  const paid = new Promise<{ kind: 'paid'; coins: number }>(resolve => {
    release = () => resolve({ kind: 'paid', coins: 250 });
  });
  const controller = createDailyController({
    today: () => '2026-12-22', getSave: () => live, t: tr(2),
    net: { claimDaily() { calls++; return paid; } },
    write(next, today, before, credited) {
      assert.equal(today, '2026-12-22');
      assert.equal(before.coins, 0);
      assert.ok(credited);
      writes++;
      live = next;
      return { kind: 'ok' };
    },
    routeSound() { sounds++; }, invalidate() {},
  });
  controller.enter();
  for (let i = 0; i < 4; i++) controller.action('daily.collect');
  assert.deepEqual(controller.action('menu.back'), { kind: 'stay' });
  assert.equal(calls, 1);
  assert.equal(writes, 0);
  const { c } = fakeCanvas();
  const words: string[] = [];
  c.fillText = value => words.push(value);
  controller.draw!(c, 100);
  assert.ok(words.includes('…'));
  release();
  await new Promise(resolve => setImmediate(resolve));
  assert.equal(writes, 1);
  assert.equal(live.coins, 250);
  assert.equal(live.daily.streakDay, 4);
  assert.equal(sounds, 1);
  controller.action('daily.collect');
  assert.equal(calls, 1);
  assert.deepEqual(controller.action('menu.back'), { kind: 'pop' });
});
