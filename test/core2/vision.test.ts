import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import type { Scenario2 } from '../../src/core2/scenario.ts';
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

test('vision: a world carries weather and lamps', () => {
  const base = SCENARIOS.range();
  const lamp = { pos: { x: 20, y: 30 } };
  const lights = [lamp];
  const scenario: Scenario2 = { ...base, weather: 'fog', lights };
  const first = createWorld2(scenario, 7);
  const second = createWorld2(scenario, 7);
  const originalLights = [{ pos: { x: 20, y: 30 } }];
  assert.equal(first.weather, 'fog');
  assert.equal(second.weather, 'fog');
  assert.deepEqual(first.lights, originalLights);
  assert.deepEqual(second.lights, originalLights);

  const [lit] = first.lights;
  const [repeatLamp] = second.lights;
  assert.ok(lit && repeatLamp);
  assert.notEqual(first.lights, lights);
  assert.notEqual(first.lights, second.lights);
  assert.notEqual(lit, lamp);
  assert.notEqual(lit, repeatLamp);
  assert.notEqual(lit.pos, lamp.pos);
  assert.notEqual(lit.pos, repeatLamp.pos);

  first.weather = 'night';
  lit.pos.x = 25;
  first.lights.push({ pos: { x: 50, y: 60 } });
  assert.equal(scenario.weather, 'fog');
  assert.deepEqual(lights, originalLights);
  assert.equal(second.weather, 'fog');
  assert.deepEqual(second.lights, originalLights);

  const edited = structuredClone(first);
  scenario.weather = 'storm';
  lamp.pos.y = 45;
  lights.push({ pos: { x: 55, y: 75 } });
  assert.deepEqual(first, edited);
  assert.equal(second.weather, 'fog');
  assert.deepEqual(second.lights, originalLights);
  const updated = createWorld2(scenario, 7);
  assert.equal(updated.weather, 'storm');
  assert.deepEqual(updated.lights, lights);

  const defaults = createWorld2(base, 7);
  assert.equal(defaults.weather, 'clear');
  assert.deepEqual(defaults.lights, []);
  assert.equal(createWorld2({ ...base, lights }, 7).weather, 'clear');
  assert.deepEqual(createWorld2({ ...base, weather: 'dusk' }, 7).lights, []);
});

test('vision: every foe kind has its eyes', async () => {
  const { FOE_EYES, SOLDIER_EYES } = await import('../../src/core2/data/index.ts');
  const enemies: { id: string; vision: number; cone: number }[] = JSON.parse(
    readFileSync(new URL('../../design2/enemies.json', import.meta.url), 'utf8'),
  );
  assert.equal(enemies.length, 12);
  assert.equal(new Set(enemies.map(({ id }) => id)).size, 12);
  assert.equal(Object.keys(FOE_EYES).length, 12);
  assert.ok(Object.values(FOE_EYES).every((eyes) => Object.keys(eyes).length === 2));
  assert.deepEqual(FOE_EYES, Object.fromEntries(enemies.map(({ id, vision, cone }) => [id, { sight: vision, cone }])));
  assert.deepEqual(SOLDIER_EYES, { sight: 340, cone: 360 });
});
