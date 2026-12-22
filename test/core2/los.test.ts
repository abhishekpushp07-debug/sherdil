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

test('los: segments cross circles and boxes', async () => {
  const { crossing } = await import('../../src/core2/los.ts');
  const circle = { kind: 'circle', x: 5, y: 4, r: 1 } as const;
  const box = { kind: 'box', x: 4, y: 3, w: 3, h: 2 } as const;
  const left = { x: 0, y: 4 };
  const right = { x: 10, y: 4 };
  const centre = { x: 5, y: 4 };
  const edge = { x: 4, y: 4 };
  for (const shape of [circle, box]) {
    assert.equal(crossing(left, right, shape), 0.4);
    assert.equal(crossing(right, left, shape), shape === circle ? 0.4 : 0.3);
    assert.equal(crossing(left, edge, shape), 1);
    assert.equal(crossing(edge, left, shape), 0);
    assert.equal(crossing(centre, left, shape), 0);
    assert.equal(crossing(centre, centre, shape), 0);
    assert.equal(crossing(edge, edge, shape), 0);
    assert.equal(crossing(left, left, shape), null);
    assert.equal(crossing(left, { x: 3.99, y: 4 }, shape), null);
    assert.equal(crossing({ x: 0, y: 2 }, { x: 10, y: 2 }, shape), null);
    assert.equal(crossing({ x: 3, y: 0 }, { x: 3, y: 8 }, shape), null);
    assert.equal(crossing({ x: 5, y: 8 }, { x: 5, y: 0 }, shape), 3 / 8);
    assert.equal(crossing({ x: 0, y: 3 }, { x: 10, y: 3 }, shape), shape === circle ? 0.5 : 0.4);
  }

  // Each diagonal touches the boundary at a single point.
  assert.equal(crossing({ x: 1, y: 6 }, { x: 7, y: 0 }, box), 0.5);
  assert.equal(crossing({ x: -2, y: 3 }, { x: 6, y: -3 }, { ...circle, r: 5 }), 0.5);
  assert.equal(crossing({ x: 0, y: 1 }, { x: 4, y: 3 }, box), 1);
  assert.equal(crossing({ x: 0, y: 3 }, { x: 5, y: 3 }, circle), 1);
  const thin = { ...box, w: 0.2, h: 0.3 };
  const rightEdge = thin.x + thin.w;
  assert.equal(crossing({ x: rightEdge, y: 2 }, { x: rightEdge, y: 4 }, thin), 0.5);

  const across = (y: number) => crossing({ x: 5 - 1e6, y }, { x: 5 + 1e6, y }, circle);
  assert.equal(across(3 - 1e-8), null);
  assert.equal(across(3), 0.5);
  const hit = across(3 + 1e-8);
  assert.ok(hit !== null && hit < 0.5 && hit > 0.499999999);
});
