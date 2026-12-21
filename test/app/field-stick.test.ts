import assert from 'node:assert/strict';
import { test } from 'node:test';
import { VIEW } from '../../src/core/data/arsenal.ts';
import { stickDisplay } from '../../src/render/field-stick.ts';

test('field stick: a drag within the safe area keeps its original position', () => {
  const stick = { origin: { x: 360, y: 500 }, handle: { x: 374.5, y: 467 } };
  assert.deepEqual(stickDisplay(stick, null), stick);
  assert.deepEqual(stickDisplay(stick, 855), stick);
});

test('field stick: captured drags clear all screen edges and radio without changing displacement', () => {
  const drags = [
    { origin: { x: 0, y: 0 }, handle: { x: -36, y: -48 } },
    { origin: { x: VIEW.w, y: VIEW.h }, handle: { x: VIEW.w + 36, y: VIEW.h + 48 } },
    { origin: { x: 360, y: 0 }, handle: { x: 360, y: -60 } },
    { origin: { x: 360, y: VIEW.h }, handle: { x: 360, y: VIEW.h + 60 } },
    { origin: { x: 0, y: 600 }, handle: { x: -60, y: 600 } },
    { origin: { x: VIEW.w, y: 600 }, handle: { x: VIEW.w + 60, y: 600 } },
  ];

  for (const radioTop of [null, 1024, 800]) {
    for (const stick of drags) {
      Object.freeze(stick.origin);
      Object.freeze(stick.handle);
      Object.freeze(stick);
      const shown = stickDisplay(stick, radioTop);
      assert.equal(shown.handle.x - shown.origin.x, stick.handle.x - stick.origin.x);
      assert.equal(shown.handle.y - shown.origin.y, stick.handle.y - stick.origin.y);

      const circles = [{ point: shown.origin, radius: 46.5 }, { point: shown.handle, radius: 20.5 }];
      for (const { point, radius } of circles) {
        assert.ok(point.x - radius >= 0 && point.x + radius <= VIEW.w);
        assert.ok(point.y - radius >= 164 && point.y + radius <= (radioTop ?? 1172));
      }
    }
  }
});
