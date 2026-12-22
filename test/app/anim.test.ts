import assert from 'node:assert/strict';
import { test } from 'node:test';
import { cycle, progress } from '../../src/render/anim.ts';

test('anim: progress depends on seconds, not frames', () => {
  assert.equal(progress(-1, 2), 0);
  assert.equal(progress(0.5, 2), 0.25);
  assert.equal(progress(3, 2), 1);
  assert.equal(progress(1, 0), 1);
  assert.equal(cycle(2.5, 2), 0.25);
  assert.equal(cycle(-0.5, 2), 0.75);
  assert.equal(cycle(4, 2), 0);
  assert.equal(cycle(4, 0), 0);
});
