import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCREENS } from '../../src/app/screens.ts';
import { tr } from '../../src/core/data/strings.ts';
import type { Ctx } from '../../src/render/primitives.ts';
import { drawRevive } from '../../src/render/revive.ts';

test('revive draw: ring shrinks', () => {
  const revive = SCREENS.find(screen => screen.id === 'revive');
  assert.ok(revive);
  const panel = revive.elements.find(element => element.kind === 'panel');
  const title = revive.elements.find(element => element.kind === 'text');
  const ring = revive.elements.find(element => element.kind === 'icon');
  const [accept, refuse] = revive.elements.filter(element => element.kind === 'button').sort((a, b) => b.w * b.h - a.w * a.h);
  assert.ok(panel && title && ring && accept && refuse);
  assert.ok(accept.w > refuse.w && accept.h > refuse.h);
  const boxes = { panel, title, ring, accept, refuse };

  const arcs: { x: number; y: number; radius: number; start: number; end: number }[] = [];
  const written: { copy: string; x: number; y: number; size: number }[] = [];
  const fontSize = () => Number(String(c.font).match(/([\d.]+)px/)?.[1] ?? 0);
  const c = new Proxy({} as Ctx, {
    get(target, key, receiver) {
      if (key === 'arc') return (x: number, y: number, radius: number, start: number, end: number) => arcs.push({ x, y, radius, start, end });
      if (key === 'fillText') return (copy: string, x: number, y: number) => written.push({ copy, x, y, size: fontSize() });
      if (key === 'measureText') return (copy: string) => ({ width: copy.length * fontSize() * .52 });
      if (key === 'createLinearGradient') return () => ({ addColorStop() {} });
      return Reflect.get(target, key, receiver) ?? (() => {});
    },
  });

  const labels = [
    { accept: 'Ad dekho, 60% health', refuse: 'Nahi' },
    { accept: 'ऐड देखो, 60% हेल्थ', refuse: 'नहीं' },
    { accept: 'Watch ad, 60% health', refuse: 'No thanks' },
  ] as const;
  for (const lang of [0, 1, 2] as const) {
    const labelsInLanguage = { ...labels[lang], title: tr(lang)('result.revive') };
    const paint = (fraction: number, seconds: number): number => {
      written.length = 0; arcs.length = 0;
      drawRevive(c, boxes, fraction, seconds, labelsInLanguage);
      for (const [area, label] of [[title, labelsInLanguage.title], [accept, labelsInLanguage.accept],
        [refuse, labelsInLanguage.refuse], [ring, String(Math.ceil(seconds))]] as const) {
        const lines = written.filter(({ y }) => y > area.y && y < area.y + area.h);
        assert.equal(lines.map(({ copy }) => copy).join(' '), label);
        for (const { copy, x, y, size } of lines) {
          assert.equal(x, area.x + area.w / 2);
          assert.ok(copy.length * size * .52 < area.w);
          assert.ok(y - size / 2 > area.y && y + size / 2 < area.y + area.h);
        }
      }
      const last = arcs.at(-1);
      assert.ok(last);
      assert.equal(last.x, ring.x + ring.w / 2);
      assert.equal(last.y, ring.y + ring.h / 2);
      assert.ok(last.radius < Math.min(ring.w, ring.h) / 2);
      assert.equal(last.start, -Math.PI / 2);
      return last.end - last.start;
    };
    assert.equal(paint(1, 5), Math.PI * 2);
    assert.equal(paint(.5, 2.5), Math.PI);
  }
});
