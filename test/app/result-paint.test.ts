import assert from 'node:assert/strict';
import { test } from 'node:test';
import type { Ctx } from '../../src/render/primitives.ts';
import { drawStars } from '../../src/render/result.ts';

test('results: stars are drawn', () => {
  const area = { x: 160, y: 400, w: 400, h: 120 };
  const stars: { points: [number, number][]; filled: boolean }[] = [];
  let points: [number, number][] = [];
  let filled = false;
  const add = (x: number, y: number) => points.push([x, y]);
  const c = {
    save() {}, restore() {}, closePath() {},
    createLinearGradient: () => ({ addColorStop() {} }),
    beginPath() { points = []; filled = false; },
    moveTo: add, lineTo: add,
    fill() { filled = true; },
    stroke() { if (points.length === 10) stars.push({ points, filled }); },
  } as unknown as Ctx;
  for (const earned of [0, 2, 3]) {
    stars.length = 0;
    drawStars(c, area, earned);
    assert.equal(stars.length, 3);
    assert.deepEqual(stars.map(star => star.filled), [0, 1, 2].map(i => i < earned));
    stars.forEach(({ points }, i) => {
      for (const [x, y] of points) {
        assert.ok(x >= area.x + i * area.w / 3 && x <= area.x + (i + 1) * area.w / 3);
        assert.ok(y >= area.y && y <= area.y + area.h);
      }
    });
  }
});
