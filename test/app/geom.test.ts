import assert from 'node:assert/strict';
import { test } from 'node:test';
import { angleDiff, angleTo, clamp, dist, dist2, lerp, must, norm, pointInRect, rotate, segDist, v } from '../../src/core/geom.ts';
import { rndRange, rngNew } from '../../src/core/rng.ts';

test('geom: norm of zero is zero', () => {
  for (const result of [norm(0, 0), norm(1e-12, 0)]) {
    assert.deepEqual(result, { x: 0, y: 0 });
    assert.ok(!Number.isNaN(result.x) && !Number.isNaN(result.y));
  }
});

test('geom: norm has length one', () => {
  const simple = norm(3, 4);
  assert.ok(Math.abs(simple.x - 0.6) < 1e-9);
  assert.ok(Math.abs(simple.y - 0.8) < 1e-9);

  for (const { x, y } of [{ x: -3, y: 4 }, { x: 3e150, y: -4e150 }]) {
    const unit = norm(x, y);
    assert.ok(Math.abs(Math.sqrt(unit.x ** 2 + unit.y ** 2) - 1) < 1e-9);
    assert.equal(Math.sign(unit.x), Math.sign(x));
    assert.equal(Math.sign(unit.y), Math.sign(y));
  }
});

test('geom: clamp keeps values in range', () => {
  assert.equal(clamp(5, 0, 10), 5);
  assert.equal(clamp(-2, 0, 10), 0);
  assert.equal(clamp(12, 0, 10), 10);
  assert.equal(clamp(0, 0, 10), 0);
  assert.equal(clamp(10, 0, 10), 10);
});

test('geom: clamp checks low first', () => {
  // Callers must pass the lower bound first.
  assert.equal(clamp(5, 10, 0), 10);
  assert.equal(clamp(20, 10, 0), 0);
});

test('geom: angleDiff at the half turn', () => {
  const epsilon = 1e-6;
  assert.equal(angleDiff(Math.PI, 0), Math.PI);
  assert.equal(angleDiff(-Math.PI, 0), -Math.PI);
  assert.ok(Math.abs(angleDiff(Math.PI + epsilon, 0) - (-Math.PI + epsilon)) < 1e-12);
  assert.ok(Math.abs(angleDiff(-Math.PI - epsilon, 0) - (Math.PI - epsilon)) < 1e-12);
});

test('geom: angleDiff stays in range', () => {
  for (let angle = -20; angle <= 20; angle += 0.25) {
    for (const reference of [-20, -Math.PI, 0, 1.25, 20]) {
      const delta = angleDiff(angle, reference);
      assert.ok(delta >= -Math.PI && delta <= Math.PI);
      assert.ok(Math.abs(Math.sin(reference + delta) - Math.sin(angle)) < 1e-9);
      assert.ok(Math.abs(Math.cos(reference + delta) - Math.cos(angle)) < 1e-9);
    }
  }
});

test('geom: segDist at the ends', () => {
  const a = { x: 0, y: 0 };
  const b = { x: 6, y: 8 };
  assert.equal(segDist(a, a, b), 0);
  assert.equal(segDist(b, a, b), 0);
  assert.equal(segDist({ x: 3, y: 4 }, a, b), 0);
  assert.equal(segDist({ x: -3, y: -4 }, a, b), 5);
  assert.equal(segDist({ x: 9, y: 12 }, a, b), 5);
  assert.equal(segDist({ x: 7, y: 1 }, a, b), 5);
});

test('geom: segDist with a point segment', () => {
  const point = { x: 2, y: -4 };
  assert.equal(segDist({ x: 5, y: 0 }, point, point), 5);
  const atPoint = segDist(point, point, point);
  assert.equal(atPoint, 0);
  assert.ok(!Number.isNaN(atPoint));
});

test('geom: dist2 is symmetric', () => {
  const rng = rngNew(42);
  for (let pair = 0; pair < 20; pair++) {
    const a = { x: rndRange(rng, -1000, 1000), y: rndRange(rng, -1000, 1000) };
    const b = { x: rndRange(rng, -1000, 1000), y: rndRange(rng, -1000, 1000) };
    assert.equal(dist2(a, b), dist2(b, a));
    assert.equal(dist(a, b), dist(b, a));
    assert.equal(dist2(a, a), 0);
    assert.equal(dist(a, a), 0);
  }
});

test('geom: rotate turns a quarter', () => {
  const start = { x: 1, y: 0 };
  const turned = rotate(start, Math.PI / 2);
  assert.notEqual(turned, start);
  assert.deepEqual(start, { x: 1, y: 0 });
  assert.ok(Math.abs(turned.x) < 1e-9);
  assert.ok(Math.abs(turned.y - 1) < 1e-9);
  const diagonal = rotate({ x: 3, y: 4 }, Math.PI / 2);
  assert.ok(Math.abs(Math.hypot(diagonal.x, diagonal.y) - 5) < 1e-9);
});

test('geom: rotate keeps length', () => {
  const vectors = [{ x: 0, y: 0 }, { x: 1, y: 0 }, { x: -3, y: 4 }, { x: 2.75, y: -1800.5 }];
  for (const start of vectors) {
    const length = Math.hypot(start.x, start.y);
    for (let i = -10; i < 10; i++) {
      const angle = i * Math.PI / 7;
      const turned = rotate(start, angle);
      assert.ok(Math.abs(Math.hypot(turned.x, turned.y) - length) < 1e-9);
      const restored = rotate(turned, -angle);
      assert.ok(Math.abs(restored.x - start.x) < 1e-9);
      assert.ok(Math.abs(restored.y - start.y) < 1e-9);
    }
  }
});

test('geom: pointInRect inside and outside', () => {
  const rect = { x: -4, y: 6, w: 10, h: 4 };
  assert.equal(pointInRect({ x: 1, y: 8 }, rect), true);
  assert.equal(pointInRect({ x: 7, y: 8 }, rect), false);
});

test('geom: pointInRect counts edges', () => {
  const rect = { x: -4, y: 6, w: 10, h: 4 };
  for (const [x, y] of [
    [-4, 6], [6, 6], [6, 10], [-4, 10],
    [-4, 8], [1, 6], [6, 8], [1, 10],
  ] as const) {
    assert.equal(pointInRect({ x, y }, rect), true, `boundary (${x}, ${y})`);
  }
  for (const [x, y] of [[-4.01, 8], [1, 5.99], [6.01, 8], [1, 10.01]] as const) {
    assert.equal(pointInRect({ x, y }, rect), false, `outside (${x}, ${y})`);
  }
});

test('geom: doc examples are true', () => {
  assert.deepEqual(v(1, 2), { x: 1, y: 2 });
  assert.equal(dist2(v(0, 0), v(3, 4)), 25);
  assert.equal(dist(v(0, 0), v(3, 4)), 5);
  assert.equal(clamp(12, 0, 10), 10);

  assert.equal(lerp(0, 10, 0.5), 5);
  assert.ok(Math.abs(angleTo(v(0, 0), v(0, 1)) - Math.PI / 2) < 1e-9);
  const unit = norm(3, 4);
  assert.ok(Math.abs(unit.x - 0.6) < 1e-9 && Math.abs(unit.y - 0.8) < 1e-9);
  assert.ok(Math.abs(angleDiff(0.5, 0.2) - 0.3) < 1e-9);

  assert.equal(segDist(v(5, 3), v(0, 0), v(10, 0)), 3);
  const turned = rotate(v(1, 0), Math.PI / 2);
  assert.ok(Math.abs(turned.x) < 1e-9 && Math.abs(turned.y - 1) < 1e-9);
  assert.equal(pointInRect(v(2, 1), { x: 0, y: 0, w: 2, h: 2 }), true);
  assert.equal(must(5, 'x'), 5);
});
