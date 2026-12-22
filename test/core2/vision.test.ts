import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import type { Zone } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('vision: three metres up gives fifteen percent', async () => {
  const { HEIGHT_EDGE } = await import('../../src/core2/data/index.ts');
  const { heightFactor } = await import('../../src/core2/vision.ts');
  assert.deepEqual(HEIGHT_EDGE, { metres: 3, factor: 1.15 });

  const world = createWorld2(SCENARIOS.range(), 7);
  const { soldier } = world;
  const [target] = world.foes;
  assert.ok(target);
  soldier.pos = { x: 12, y: 11 };
  target.pos = { x: 22, y: 20 };
  const fromZone: Zone = { shape: { kind: 'box', x: 10, y: 10, w: 2, h: 2 }, surface: 'ground', ground: 0 };
  const toZone: Zone = { shape: { kind: 'circle', x: 20, y: 20, r: 2 }, surface: 'ground', ground: 0 };
  world.zones = [fromZone, toZone];

  for (const [from, to, stance, targetStance, factor] of [
    [5, 2, 'prone', 'stand', 1.15],
    [4.9, 2, 'stand', 'prone', 1],
    [2, 7, 'stand', 'stand', 1],
    [5.25, 2, 'crouch', 'stand', 1.15],
    [4, 4, 'stand', 'prone', 1],
  ] as const) {
    fromZone.ground = from;
    toZone.ground = to;
    soldier.stance = stance;
    target.stance = targetStance;
    assert.equal(heightFactor(world, soldier.pos, target.pos), factor);
  }

  const outside = { x: 6, y: 6 };
  fromZone.ground = 3;
  assert.equal(heightFactor(world, soldier.pos, outside), 1.15);
  assert.equal(heightFactor(world, outside, soldier.pos), 1);
});

test('vision: new worlds have independent environment defaults', () => {
  const scenario = SCENARIOS.range();
  const first = createWorld2(scenario, 7);
  const second = createWorld2(scenario, 7);
  assert.equal(first.weather, 'clear');
  assert.equal(second.weather, 'clear');
  assert.equal(first.lights.length, 0);
  assert.equal(second.lights.length, 0);
  assert.notEqual(first.lights, second.lights);

  first.weather = 'storm';
  first.lights.push({ pos: { x: 4, y: 5 } });
  assert.equal(first.weather, 'storm');
  assert.equal(first.lights.length, 1);
  assert.equal(second.weather, 'clear');
  assert.deepEqual(second.lights, []);
  assert.deepEqual(createWorld2(scenario, 7), second);
});
