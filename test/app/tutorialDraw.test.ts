import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCREENS } from '../../src/app/screens.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import type { Ctx } from '../../src/render/primitives.ts';
import { drawPrompt } from '../../src/render/tutorial.ts';

test('prompt draw: writes the line', () => {
  const panel = SCREENS.find(screen => screen.id === 'hud')?.elements.find(element => element.content === 'tutorial prompt');
  assert.deepEqual(panel, { kind: 'panel', x: 60, y: 970, w: 600, h: 100, content: 'tutorial prompt' });
  assert.ok(panel.y + panel.h < 1090);
  const drawn: { copy: string; x: number; y: number; size: number }[] = [];
  const fontSize = () => Number(String(c.font).match(/([\d.]+)px/)?.[1] ?? 0);
  const widthOf = (value: string, size: number) => value.length * size * .53;
  const c = new Proxy({} as Ctx, {
    get(target, key, receiver) {
      if (key === 'fillText') return (copy: string, x: number, y: number) => drawn.push({ copy, x, y, size: fontSize() });
      if (key === 'measureText') return (value: string) => ({ width: widthOf(value, fontSize()) });
      if (key === 'createLinearGradient') return () => ({ addColorStop() {} });
      return Reflect.get(target, key, receiver) ?? (() => {});
    },
  });

  const hints = Object.entries(STRINGS).filter(([key]) => key.startsWith('tut.')).flatMap(([, copy]) => copy);
  assert.ok(hints.length >= 12);
  let wrapped = false;
  for (const copy of hints) {
    drawn.length = 0;
    drawPrompt(c, panel, copy);
    assert.equal(drawn.map(({ copy }) => copy).join(' '), copy);
    assert.ok(drawn.length <= 2);
    wrapped ||= drawn.length === 2;
    for (const { x, y, size, copy } of drawn) {
      assert.equal(x, panel.x + panel.w / 2);
      assert.ok(widthOf(copy, size) < panel.w);
      assert.ok(y - size / 2 > panel.y && y + size / 2 < panel.y + panel.h);
    }
  }
  assert.ok(wrapped);
});
