import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { claim } from '../../src/app/daily.ts';
import { drawDailyScreen } from '../../src/app/daily-screen.ts';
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
