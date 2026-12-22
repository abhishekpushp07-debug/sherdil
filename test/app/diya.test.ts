import assert from 'node:assert/strict';
import { test } from 'node:test';
import { drawDiya } from '../../src/render/diya.ts';
import type { Ctx } from '../../src/render/primitives.ts';

function capture(x: number, y: number, w: number, h: number, seconds: number): [number, number][] {
  const points: [number, number][] = [];
  let transform = { x: 0, y: 0, sx: 1, sy: 1 };
  const defaults = { fillStyle: '#102820', strokeStyle: '#684923', lineWidth: 7, lineCap: 'square' };
  const saved: { transform: typeof transform; paint: typeof defaults }[] = [];
  const point = (px: number, py: number) => points.push([transform.x + transform.sx * px, transform.y + transform.sy * py]);
  const gradient = () => ({ addColorStop() {} });
  const context = {
    ...defaults,
    save(): void {
      const { fillStyle, strokeStyle, lineWidth, lineCap } = this;
      saved.push({ transform: { ...transform }, paint: { fillStyle, strokeStyle, lineWidth, lineCap } });
    },
    restore(): void {
      const state = saved.pop();
      assert.ok(state);
      transform = state.transform;
      Object.assign(this, state.paint);
    },
    translate(px: number, py: number) { transform.x += transform.sx * px; transform.y += transform.sy * py; },
    scale(sx: number, sy: number) { transform.sx *= sx; transform.sy *= sy; },
    beginPath() {}, closePath() {}, fill() {}, stroke() {},
    moveTo: point, lineTo: point,
    bezierCurveTo(ax: number, ay: number, bx: number, by: number, cx: number, cy: number) {
      point(ax, ay); point(bx, by); point(cx, cy);
    },
    quadraticCurveTo(ax: number, ay: number, bx: number, by: number) { point(ax, ay); point(bx, by); },
    ellipse(px: number, py: number, rx: number, ry: number) { point(px - rx, py - ry); point(px + rx, py + ry); },
    createLinearGradient: gradient,
    createRadialGradient: gradient,
  };
  drawDiya(context as unknown as Ctx, x, y, w, h, seconds);
  assert.equal(saved.length, 0);
  assert.deepEqual(transform, { x: 0, y: 0, sx: 1, sy: 1 });
  const { fillStyle, strokeStyle, lineWidth, lineCap } = context;
  assert.deepEqual({ fillStyle, strokeStyle, lineWidth, lineCap }, defaults);
  assert.ok(points.length > 20);
  for (const [px, py] of points) assert.ok(px >= x && px <= x + w && py >= y && py <= y + h, `${px}, ${py}`);
  return points;
}

test('diya: stays in box', () => {
  const initial = capture(320, 160, 80, 120, 0);
  assert.notDeepEqual(capture(320, 160, 80, 120, 1.1), initial);
  assert.deepEqual(capture(320, 160, 80, 120, 0), initial);
  capture(32, 48, 230, 180, 4);
  capture(15, 20, 44, 96, 9);
});
