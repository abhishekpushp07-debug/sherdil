import assert from 'node:assert/strict';
import { test } from 'node:test';
import { drawMeter, meterFrame, meterNew, speedForKey } from '../../src/app/devOverlay.ts';
import type { Ctx } from '../../src/render/primitives.ts';

test('devOverlay: fps meter averages one second', () => {
  const start = 7400;
  const initial = meterNew();
  let meter = meterFrame(initial, start);
  assert.deepEqual(initial, meterNew());
  for (let i = 1; i < 60; i++) {
    meter = meterFrame(meter, start + i * 16.67);
    assert.equal(meter.fps, 0);
  }
  const nextWindow = start + 60 * 16.67;
  meter = meterFrame(meter, nextWindow);
  assert.equal(meter.fps, 60);

  for (let i = 1; i < 30; i++) {
    meter = meterFrame(meter, nextWindow + i * 33.34);
    assert.equal(meter.fps, 60);
  }
  assert.equal(meterFrame(meter, nextWindow + 30 * 33.34).fps, 30);
});

test('devOverlay: drawMeter paints the rate', () => {
  const boxes: [number, number][] = [];
  const labels: [string, number][] = [];
  let savedAlpha = 1;
  let alpha = 0.8;
  const ctx = {
    get globalAlpha() { return alpha; },
    set globalAlpha(value: number) { alpha = value; },
    save() { savedAlpha = alpha; },
    restore() { alpha = savedAlpha; },
    beginPath() {},
    rect(x, y) { boxes.push([x, y]); },
    fill() {},
    fillText(label) { labels.push([label, alpha]); },
  } satisfies Partial<Ctx>;

  drawMeter(ctx as unknown as Ctx, { ...meterNew(), fps: 60 });

  assert.deepEqual(boxes, [[8, 1180]]);
  assert.deepEqual(labels, [['60 fps', 0.5]]);
  assert.equal(ctx.globalAlpha, 0.8);
});

test('devOverlay: keys choose the speed', () => {
  assert.equal(speedForKey('-'), 0.25);
  assert.equal(speedForKey('='), 4);
  assert.equal(speedForKey('0'), 1);
  for (const key of ['x', '1', '2', '3']) assert.equal(speedForKey(key), null);
});
