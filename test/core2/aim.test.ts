import assert from 'node:assert/strict';
import { test } from 'node:test';
import { WEAPONS2 } from '../../src/core2/data/weapons.ts';

test('aim: range factor falls from r_opt to r_max', async () => {
  const { rangeFactor } = await import('../../src/core2/aim.ts');
  const { insas, khukri } = WEAPONS2;
  for (const [metres, factor] of [
    [0, 1], [45, 1], [77.5, 0.675], [110, 0.35], [126, 0.35],
    [126.5, 0.35], [126.50000000000001, 0], [127, 0],
  ] as const) {
    assert.equal(rangeFactor(insas, metres), factor, `${metres} m`);
  }

  const boost = 1.15;
  assert.equal(rangeFactor(insas, 51, boost), 1);
  assert.equal(rangeFactor(insas, 51.75, boost), 1);
  assert.ok(Math.abs(rangeFactor(insas, 89.125, boost) - 0.675) < 1e-12);
  assert.equal(rangeFactor(insas, 126.5, boost), 0.35);
  assert.equal(rangeFactor(insas, 145.475, boost), 0.35);
  assert.equal(rangeFactor(insas, 145.47500000000002, boost), 0);

  // Equal optimal and maximum range leaves no interpolation interval.
  assert.equal(rangeFactor(khukri, 1.6), 1);
  assert.equal(rangeFactor(khukri, 1.7), 0.35);
});
