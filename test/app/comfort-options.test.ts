import assert from 'node:assert/strict';
import { test } from 'node:test';
import { heartbeat } from '../../src/audio/sfx.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { fxNew, fxStep, hurtAlpha } from '../../src/render/fx.ts';

test('comfort: hurt edge does not strobe', () => {
  const fx = fxNew();
  const starts: number[] = [];
  const beats: number[] = [];
  for (let tick = 1; tick <= 90; tick++) {
    fxStep(fx, [{ type: 'hurt', amount: 1 }]);
    if (hurtAlpha(fx.hurt) === 0.55) starts.push(tick);
    if (heartbeat(true, tick)) beats.push(tick);
  }

  assert.equal(starts[0], 1);
  assert.ok(starts.length > 1);
  assert.ok(starts.slice(1).every((start, index) => (start - starts[index]!) * DT >= 0.34));
  assert.deepEqual(beats, [30, 60, 90]);
  const isolated = fxNew();
  fxStep(isolated, [{ type: 'hurt', amount: 1 }]);
  assert.equal(isolated.hurt, 0.35);
  for (let tick = 0; tick < 11; tick++) fxStep(isolated, []);
  assert.equal(isolated.hurt, 0);
});
