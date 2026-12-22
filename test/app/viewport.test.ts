import assert from 'node:assert/strict';
import { test } from 'node:test';
import { backing, fit, isLandscape, ratio, toLogical, type View } from '../../src/app/viewport.ts';

const tolerance = 0.001;

function near(actual: number, expected: number): void {
  assert.ok(Math.abs(actual - expected) <= tolerance, `expected ${actual} near ${expected}`);
}

function checkRoundTrips(view: View): void {
  for (const [x, y] of [[0, 0], [361, 773], [720, 1280]] as const) {
    const point = toLogical(view, view.x + x * view.scale, view.y + y * view.scale);
    assert.ok(point);
    near(point.x, x);
    near(point.y, y);
  }
}

function checkBounds(view: View, width: number, height: number): void {
  assert.ok(view.x >= -tolerance && view.y >= -tolerance);
  assert.ok(view.x + 720 * view.scale <= width + tolerance);
  assert.ok(view.y + 1280 * view.scale <= height + tolerance);
}

test('viewport: fits a 360 by 640 screen', () => {
  assert.deepEqual(fit(360, 640), { scale: 0.5, x: 0, y: 0 });
});

test('viewport: adds bars without stretching', () => {
  assert.deepEqual(fit(360, 800), { scale: 0.5, x: 0, y: 80 });
  assert.deepEqual(fit(500, 640), { scale: 0.5, x: 70, y: 0 });
});

test('viewport: ratio is capped at 2', () => {
  assert.equal(ratio(1), 1);
  assert.equal(ratio(2), 2);
  assert.equal(ratio(3.5), 2);
  assert.equal(ratio(0.75), 0.75);
  for (const invalid of [undefined, 0, -1, NaN, Infinity]) assert.equal(ratio(invalid), 1);
});

test('viewport: backing size follows the ratio', () => {
  assert.deepEqual(backing(360, 800, 3), { width: 720, height: 1600, scale: 1, x: 0, y: 160 });
  const fractional = backing(321.32, 639.6, 1.5);
  assert.equal(fractional.width, 482);
  assert.equal(fractional.height, 959);
  assert.equal(fractional.scale, 482 / 720);
});

test('viewport: safe area insets shrink the space', () => {
  assert.deepEqual(fit(360, 800, { top: 40, bottom: 20 }), { scale: 0.5, x: 0, y: 90 });
  assert.deepEqual(fit(500, 640, { left: 100, right: 20 }), { scale: 0.5, x: 110, y: 0 });
  assert.deepEqual(fit(360, 800, { left: 360 }), { scale: 0, x: 0, y: 0 });
  assert.deepEqual(fit(360, 640, { left: -4, top: NaN }), fit(360, 640));
  assert.deepEqual(backing(360, 800, 3, { top: 40, bottom: 20 }), {
    width: 720, height: 1600, scale: 1, x: 0, y: 180,
  });
});

test('viewport: pointer maps to logical coordinates', () => {
  const view = fit(500, 800);
  assert.deepEqual(toLogical(view, 250, 400), { x: 360, y: 640 });
  assert.deepEqual(toLogical(view, 25, 0), { x: 0, y: 0 });
  assert.deepEqual(toLogical(view, 0, 810), { x: -40, y: 1296 });
  assert.deepEqual(toLogical(fit(360, 800, { top: 40, bottom: 20 }), 180, 410), { x: 360, y: 640 });
  assert.equal(toLogical(fit(0, 800), 180, 410), null);
  assert.equal(toLogical(view, Infinity, 410), null);
});

test('viewport: transform holds on tall phones', () => {
  for (const [width, height, scale, y] of [[360, 780, 0.5, 70], [412, 915, 0.5722222222, 91.27777778]] as const) {
    const view = fit(width, height);
    near(view.scale, scale);
    near(view.x, 0);
    near(view.y, y);
    checkBounds(view, width, height);
    checkRoundTrips(view);
  }
});

test('viewport: transform holds on tablet and small', () => {
  for (const [width, height, scale, x] of [[768, 1024, 0.8, 96], [320, 568, 0.44375, 0.25]] as const) {
    const view = fit(width, height);
    near(view.scale, scale);
    near(view.x, x);
    near(view.y, 0);
    checkBounds(view, width, height);
    checkRoundTrips(view);
  }
});

test('viewport: transform holds with insets', () => {
  const view = fit(1280, 720, { left: 40 });
  near(view.scale, 0.5625);
  near(view.x, 457.5);
  near(view.y, 0);
  assert.ok(view.x >= 40);
  checkBounds(view, 1280, 720);
  checkRoundTrips(view);

  const barX = view.x - 100 * view.scale;
  const barY = view.y + 640 * view.scale;
  assert.ok(barX >= 40 && barX < view.x);
  assert.deepEqual(toLogical(view, barX, barY), { x: -100, y: 640 });
});

test('viewport: wider than tall is landscape', () => {
  assert.equal(isLandscape(800, 360, true), true);
  assert.equal(isLandscape(360, 800, true), false);
  assert.equal(isLandscape(500, 500, true), false);
  assert.equal(isLandscape(800, 360, false), false);
  assert.equal(isLandscape(800, 0, true), false);
  assert.equal(isLandscape(Infinity, 360, true), false);
});
