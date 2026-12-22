import assert from 'node:assert/strict';
import { test } from 'node:test';
import { MISSIONS } from '../../src/core/data/missions.ts';
import { planFit } from '../../src/render/plan.ts';

test('brief: plan fits 500 by 560 for every mission', () => {
  assert.equal(MISSIONS.length, 20);
  for (const { id, size } of MISSIONS) {
    const { columns, scale, columnWidth, columnHeight, gap, left, top } = planFit(size, 500, 560);
    const span = columns * columnWidth + (columns - 1) * gap;
    assert.equal(columns, Math.ceil(size.h / 3200));
    assert.ok(scale > 0 && gap > 0);
    assert.equal(columnWidth, size.w * scale);
    assert.equal(columnHeight, Math.min(3200, size.h) * scale);
    assert.ok(left >= 0 && left + span <= 500, `mission ${id} horizontal bounds`);
    assert.ok(top >= 0 && top + columnHeight <= 560, `mission ${id} vertical bounds`);
    assert.ok(Math.abs(2 * left + span - 500) < 1e-8);
    assert.ok(Math.abs(2 * top + columnHeight - 560) < 1e-8);
  }
});
