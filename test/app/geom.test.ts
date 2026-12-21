import assert from 'node:assert/strict';
import { test } from 'node:test';
import { norm } from '../../src/core/geom.ts';

test('geom: norm of zero is zero', () => {
  for (const result of [norm(0, 0), norm(1e-12, 0)]) {
    assert.deepEqual(result, { x: 0, y: 0 });
    assert.ok(!Number.isNaN(result.x) && !Number.isNaN(result.y));
  }
});
