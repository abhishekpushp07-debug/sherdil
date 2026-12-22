import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { createI18n } from '../../src/app/i18n.ts';
import { newSave } from '../../src/app/save.ts';
import { hitTest, SCREENS } from '../../src/app/screens.ts';
import { createSettingsController } from '../../src/app/settings.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import type { Ctx } from '../../src/render/primitives.ts';

test('settings: each switch moves within its design row as its label changes', () => {
  const c = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  const labels: string[] = [];
  const thumbs: number[] = [];
  const screen = SCREENS.find(s => s.id === 'settings')!;
  const rows = screen.elements.filter(e => e.kind === 'list' && e.content !== 'settings.lang');
  assert.equal(rows.length, 5);
  for (const row of rows) {
    assert.equal(hitTest(screen, row.x + row.w - 67, row.y + row.h / 2), row.content);
  }
  const arc = c.arc.bind(c);
  c.fillText = label => { labels.push(label); };
  c.arc = (x, y, r, start, end, ccw) => {
    const { e, f } = c.getTransform();
    const row = rows[thumbs.length];
    if (row && x + e > row.x + row.w * .75 && y + f >= row.y && y + f <= row.y + row.h) {
      assert.ok(x + e + r < row.x + row.w);
      assert.ok(y + f - r > row.y && y + f + r < row.y + row.h);
      thumbs.push(x + e);
    }
    arc(x, y, r, start, end, ccw);
  };
  for (const lang of [0, 1, 2] as const) {
    let save = newSave();
    save.lang = lang;
    const { t } = createI18n(STRINGS, lang);
    const page = createSettingsController({ t, getSave: () => save, changeSave(next) { save = next; } });
    const draw = () => {
      labels.length = thumbs.length = 0;
      page.draw?.(c, 0);
      assert.equal(thumbs.length, rows.length);
      return thumbs.slice();
    };
    const on = draw();
    for (const row of rows) page.action(row.content);
    const off = draw();
    for (const [i, row] of rows.entries()) {
      assert.ok(on[i]! > off[i]!);
      assert.ok(labels.includes(t(row.content) + ': ' + t('settings.off')));
    }
  }
});
