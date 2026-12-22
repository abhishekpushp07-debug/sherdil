import assert from 'node:assert/strict';
import { test } from 'node:test';
import type { Ctx } from '../../src/render/primitives.ts';
import { drawCoins, drawLost, drawStars, drawStatRows } from '../../src/render/result.ts';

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

function textCapture() {
  const written: { str: string; x: number; y: number; align: CanvasTextAlign; size: number }[] = [];
  const c = {
    textAlign: 'left' as CanvasTextAlign, font: '',
    save() {}, restore() {}, beginPath() {}, moveTo() {}, lineTo() {}, closePath() {},
    arc() {}, rect() {}, roundRect() {}, fill() {}, stroke() {},
    createLinearGradient: () => ({ addColorStop() {} }),
    measureText(this: { font: string }, str: string) { return { width: str.length * fontSize(this.font) / 2 }; },
    fillText(this: { textAlign: CanvasTextAlign; font: string }, str: string, x: number, y: number) {
      written.push({ str, x, y, align: this.textAlign, size: fontSize(this.font) });
    },
  } as unknown as Ctx;
  return { c, written };
}

function fontSize(font: string): number { return Number(font.match(/([\d.]+)px/)?.[1] ?? 0); }

test('results: rows and coins are written', () => {
  const { c, written } = textCapture();
  const stats = { x: 110, y: 540, w: 500, h: 150 };
  const coins = { x: 110, y: 710, w: 500, h: 110 };
  const rows = [{ label: 'Dher', value: '18' }, { label: 'Samay', value: '1:05' }, { label: 'Health gayi', value: '24' }];
  drawStatRows(c, stats, rows);
  drawCoins(c, coins, 'Sikke', 75);
  assert.deepEqual(written.map(({ str }) => str), ['Dher', '18', 'Samay', '1:05', 'Health gayi', '24', 'Sikke', '75']);
  for (const [i, { x, y, align }] of written.entries()) {
    const area = i < 6 ? stats : coins;
    assert.ok(x > area.x && x < area.x + area.w);
    assert.ok(y > area.y && y < area.y + area.h);
    assert.equal(align, i % 2 ? 'right' : 'left');
  }
  assert.deepEqual(written.slice(0, 6).map(({ y }) => y), [565, 565, 615, 615, 665, 665]);
});

test('results: lost screen is written', () => {
  const { c, written } = textCapture();
  const stats = { x: 110, y: 440, w: 500, h: 150 };
  const tip = { x: 110, y: 610, w: 500, h: 80 };
  const rows = [{ label: 'ढेर', value: '18' }, { label: 'समय', value: '1:05' }, { label: 'कितनी दूर', value: '42%' }];
  const advice = 'खुले रास्ते की ओर जाने से पहले किसी बड़ी चट्टान की आड़ लो।';
  drawLost(c, { stats, tip }, rows, advice);
  assert.deepEqual(written.slice(0, 6).map(({ str }) => str), ['ढेर', '18', 'समय', '1:05', 'कितनी दूर', '42%']);
  const lines = written.slice(6);
  assert.equal(lines.length, 2);
  assert.equal(lines.map(({ str }) => str).join(' '), advice);
  for (const { str, x, y, align, size } of lines) {
    assert.equal(x, tip.x + tip.w / 2);
    assert.equal(align, 'center');
    assert.ok(y - size / 2 > tip.y && y + size / 2 < tip.y + tip.h);
    assert.ok(str.length * size / 2 < tip.w);
  }
  assert.ok(lines[1]!.y - lines[0]!.y > lines[0]!.size);
});
