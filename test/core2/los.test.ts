import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('los: heights are as designed', async () => {
  const { COVER_HEIGHT, EYE_HEIGHT, eyeOf } = await import('../../src/core2/data/index.ts');
  assert.deepEqual(COVER_HEIGHT, { low: 1, high: 2.2, wall: 3 });
  assert.deepEqual(EYE_HEIGHT, { stand: 1.6, crouch: 1, prone: 0.3 });

  const { soldier, foes } = createWorld2(SCENARIOS.range(), 7);
  const [foe] = foes;
  assert.ok(foe);
  for (const [stance, height] of [['stand', 1.6], ['crouch', 1], ['prone', 0.3]] as const) {
    soldier.stance = stance;
    foe.stance = stance;
    assert.equal(eyeOf(soldier), height);
    assert.equal(eyeOf(foe), height);
  }
});
