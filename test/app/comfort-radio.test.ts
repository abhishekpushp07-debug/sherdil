import assert from 'node:assert/strict';
import { test } from 'node:test';
import { ENDLESS, MISSIONS } from '../../src/core/data/missions.ts';
import { tr } from '../../src/core/data/strings.ts';
import { DEFAULT_COMFORT, formatNumber } from '../../src/render/comfort.ts';
import { fxNew } from '../../src/render/fx.ts';
import { drawRadio } from '../../src/render/field-panels.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('comfort radio: every caption fits in two lines at large size with either digit style', () => {
  const keys = new Set([...MISSIONS, ENDLESS].flatMap(m => m.radio.map(item => item.key)));
  const { c } = fakeCanvas(), fx = fxNew(false);
  const calls: string[] = [];
  c.fillText = value => { calls.push(value); };
  for (const language of [0,1,2] as const) for (const numbers of ['hindi','latin'] as const) {
    const label = tr(language);
    for (const key of keys) {
      fx.radio = { key, age: 0 };
      drawRadio(c, fx, label, 956, { ...DEFAULT_COMFORT, bigText: true, numbers });
      assert.ok(calls.length <= 3);
      assert.equal(calls.slice(1).join(' '),formatNumber(label(key),numbers).trim().replace(/\s+/g,' '),key);
      calls.length = 0;
    }
  }
});
