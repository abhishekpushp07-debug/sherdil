import assert from 'node:assert/strict';
import { test } from 'node:test';
import { clamp, norm } from '../../src/core/geom.ts';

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
