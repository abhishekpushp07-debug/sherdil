import assert from 'node:assert/strict';
import { test } from 'node:test';
import type { EnemyKind, GameEvent } from '../../src/core/types.ts';
import { fxNew as drawFxNew, fxStep as drawFxStep } from '../../src/render/draw.ts';
import { fxNew, fxStep } from '../../src/render/fx.ts';
import { PAL } from '../../src/render/paint.ts';

const kill = (kind: EnemyKind = 'sipahi'): GameEvent => ({ type: 'kill', kind, pos: { x: 60, y: 90 } });

test('fx: a kill leaves one stain and sparks', () => {
  assert.equal(drawFxNew, fxNew);
  assert.equal(drawFxStep, fxStep);
  const fx = fxNew();
  fxStep(fx, [kill()]);
  assert.equal(fx.decals.length, 1);
  assert.equal(fx.sparks.length, 6);
  assert.ok(fx.sparks.every(({ color }) => color === PAL.blood));
});
