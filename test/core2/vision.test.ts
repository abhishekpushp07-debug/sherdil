import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import { crossing } from '../../src/core2/los.ts';
import { checkScenario, type Scenario2 } from '../../src/core2/scenario.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2 } from '../../src/core2/step.ts';
import type { Weather2, Zone } from '../../src/core2/types.ts';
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

test('vision: weather sets the range', async () => {
  const { FOE_EYES, WEATHER2 } = await import('../../src/core2/data/index.ts');
  const { visionRange } = await import('../../src/core2/vision.ts');
  const designs: { id: Weather2; vision: number }[] = JSON.parse(
    readFileSync(new URL('../../design2/weather.json', import.meta.url), 'utf8'),
  );
  assert.equal(designs.length, 6);
  assert.equal(new Set(designs.map(({ id }) => id)).size, 6);
  assert.deepEqual(WEATHER2, Object.fromEntries(designs.map(({ id, vision }) => [id, vision])));

  const scenario = SCENARIOS.range();
  const [first] = scenario.foes;
  assert.ok(first);
  const foeKinds = Object.keys(FOE_EYES) as (keyof typeof FOE_EYES)[];
  const world = createWorld2({
    ...scenario, foes: foeKinds.map((kind, index) => ({ ...first, kind, id: 10 + index })),
  }, 7);
  const bandookchi = world.foes.find(({ kind }) => kind === 'bandookchi');
  const sentry = world.foes.find(({ kind }) => kind === 'pehredar');
  assert.ok(bandookchi && sentry);
  const cases = [
    ['clear', 1, 45, 35, 340], ['dusk', 0.8, 36, 28, 272], ['night', 0.5, 22.5, 17.5, 170],
    ['fog', 0.6, 27, 21, 204], ['blizzard', 0.4, 18, 14, 136], ['storm', 0.4, 18, 14, 136],
  ] as const;
  for (const [weather, factor, rifleRange, sentryRange, soldierRange] of cases) {
    world.weather = weather;
    assert.equal(WEATHER2[weather], factor);
    assert.equal(visionRange(world, bandookchi), rifleRange);
    assert.equal(visionRange(world, sentry), sentryRange);
    assert.equal(visionRange(world, world.soldier), soldierRange);
    assert.deepEqual(world.foes.map((foe) => visionRange(world, foe)),
      foeKinds.map((kind) => FOE_EYES[kind].sight * factor));
  }

  for (const kind of ['unknown', 'constructor', '__proto__']) {
    assert.throws(() => visionRange(world, { ...bandookchi, kind }), /Unknown foe kind/);
  }
});

test('vision: lamplight beats the night', async () => {
  const { LAMP_SIGHT_RADIUS } = await import('../../src/core2/data/index.ts');
  const { visionRange } = await import('../../src/core2/vision.ts');
  const { light }: { light: string } = JSON.parse(
    readFileSync(new URL('../../design2/senses.json', import.meta.url), 'utf8'),
  );
  assert.equal(LAMP_SIGHT_RADIUS, 10);
  assert.ok(light.includes(`within ${LAMP_SIGHT_RADIUS} m of a lamp or fire: full`));

  const world = createWorld2({
    ...SCENARIOS.range(), weather: 'night', lights: [{ pos: { x: 10, y: 10 } }, { pos: { x: 40, y: 40 } }],
  }, 7);
  const [viewer] = world.foes;
  assert.ok(viewer);
  viewer.pos = { x: 10, y: 10 };
  const lit = { x: 45, y: 46 };
  const edge = { x: 46, y: 48 };
  const justOutside = { x: 46, y: 48.01 };
  const unlit = { x: 55, y: 55 };

  for (const [weather, normal] of [['night', 22.5], ['dusk', 36]] as const) {
    world.weather = weather;
    assert.equal(visionRange(world, viewer, lit), 45);
    assert.equal(visionRange(world, viewer, edge), 45);
    assert.equal(visionRange(world, viewer, justOutside), normal);
    assert.equal(visionRange(world, viewer, unlit), normal);
    assert.equal(visionRange(world, viewer), normal);
  }

  for (const [weather, normal] of [['fog', 27], ['storm', 18], ['blizzard', 18], ['clear', 45]] as const) {
    world.weather = weather;
    assert.equal(visionRange(world, viewer, lit), normal);
    assert.equal(visionRange(world, viewer, unlit), normal);
  }
});

test('vision: cone, range, stance and cover all count', async () => {
  const { canSee } = await import('../../src/core2/vision.ts');
  const { makeCover } = await import('../../src/core2/cover.ts');
  const world = createWorld2({ ...SCENARIOS.range(), size: { w: 500, h: 500 }, cover: [] }, 7);
  const { soldier } = world;
  const foe = world.foes[0]!;
  assert.equal(foe.kind, 'bandookchi');
  const spotted = () => canSee(world, foe, soldier);
  const seenBySoldier = () => canSee(world, soldier, foe);
  foe.pos = { x: 100, y: 100 };
  soldier.pos = { x: 80, y: 100 };
  soldier.facing = Math.PI;
  assert.equal(spotted(), false);
  assert.equal(seenBySoldier(), true);

  for (const sign of [-1, 1]) {
    soldier.pos = { x: 120, y: 100 };
    foe.facing = sign * 55 * Math.PI / 180;
    assert.equal(spotted(), true);
    foe.facing = sign * 55.001 * Math.PI / 180;
    assert.equal(spotted(), false);
    foe.facing = sign * (Math.PI - 0.02);
    soldier.pos = { x: 80, y: 100 - sign };
    assert.equal(spotted(), true);
  }

  foe.facing = 0;
  foe.stance = 'prone';
  for (const [stance, range] of [['stand', 45], ['crouch', 33.75], ['prone', 22.5]] as const) {
    soldier.stance = stance;
    soldier.pos = { x: 100 + range, y: 100 };
    assert.equal(spotted(), true);
    soldier.pos.x += 0.001;
    assert.equal(spotted(), false);
  }
  soldier.pos = { x: 270, y: 100 };
  soldier.facing = 0;
  assert.equal(seenBySoldier(), true);
  soldier.pos.x += 0.001;
  assert.equal(seenBySoldier(), false);

  world.weather = 'night';
  soldier.pos = { x: 130, y: 100 };
  soldier.stance = 'crouch';
  foe.stance = 'stand';
  world.lights = [{ pos: foe.pos }];
  assert.equal(spotted(), false);
  world.lights = [{ pos: soldier.pos }];
  assert.equal(spotted(), true);
  soldier.stance = 'prone';
  assert.equal(spotted(), false);
  soldier.stance = 'crouch';
  foe.facing = Math.PI;
  assert.equal(spotted(), false);
  foe.facing = 0;

  const wall = { kind: 'box', x: 128, y: 98, w: 1, h: 4 } as const;
  world.cover = [makeCover('stone_wall_low', wall, 1)];
  assert.equal(spotted(), false);
  assert.equal(seenBySoldier(), true);
  world.zones = [{ shape: { kind: 'circle', ...foe.pos, r: 1 }, surface: 'grass', ground: 3 }];
  assert.equal(spotted(), true);
  world.zones = [];
  soldier.stance = 'stand';
  assert.equal(spotted(), true);
  world.cover = [makeCover('brick_wall', wall, 1)];
  assert.equal(spotted(), false);
  assert.equal(seenBySoldier(), false);
});

test('vision: new worlds have independent sight lists', () => {
  const scenario = SCENARIOS.range();
  const first = createWorld2(scenario, 7);
  const second = createWorld2(scenario, 7);
  assert.equal(first.visible.length, 0);
  assert.equal(second.visible.length, 0);
  assert.notEqual(first.visible, second.visible);

  const [foe] = first.foes;
  assert.ok(foe);
  first.visible.push(foe.id);
  assert.deepEqual(first.visible, [foe.id]);
  assert.deepEqual(second.visible, []);
  assert.deepEqual(createWorld2(scenario, 7).visible, []);
});

test('vision: the visible list follows cover', () => {
  const scenario = SCENARIOS.range();
  const [foe] = scenario.foes;
  assert.ok(foe);
  const world = createWorld2({
    ...scenario,
    size: { w: 400, h: 120 },
    soldier: { x: 10, y: 20 },
    cover: [{ id: 50, kind: 'brick_wall', shape: { kind: 'box', x: 20, y: 18, w: 1, h: 4 } }],
    items: [],
    foes: [
      { ...foe, id: 40, pos: { x: 30, y: 30 } },
      { ...foe, id: 7, pos: { x: 15, y: 20 } },
      { ...foe, id: 12, pos: { x: 20, y: 30 } },
      { ...foe, id: 3, pos: { x: 380, y: 20 } },
    ],
  }, 7);
  const list = world.visible;
  const [moving] = world.foes;
  assert.ok(moving);
  step2(world, NEUTRAL);
  assert.deepEqual(list, [7, 12, 40]);

  moving.pos.y = 20;
  list.push(999);
  step2(world, NEUTRAL);
  assert.deepEqual(list, [7, 12]);
  moving.pos.y = 30;
  step2(world, NEUTRAL);
  assert.deepEqual(list, [7, 12, 40]);
  assert.deepEqual(world.foes.map(({ id }) => id), [40, 7, 12, 3]);

  world.foes.length = 0;
  step2(world, NEUTRAL);
  assert.equal(world.visible, list);
  assert.deepEqual(list, []);
  assert.equal(world.tick, 4);
});

test('vision: the sight ground hides two of four foes', () => {
  const scenario = SCENARIOS.sight();
  assert.equal(scenario.id, 'sight');
  assert.deepEqual(checkScenario(scenario), []);
  assert.deepEqual(scenario.soldier, { x: scenario.size.w / 2, y: scenario.size.h / 2 });
  const world = createWorld2(scenario, 7);
  const { cover, soldier } = world;
  assert.deepEqual(cover.map(({ id, kind, height }) => [id, kind, height]), [
    [1, 'boulder', 'high'], [2, 'brick_wall', 'wall'], [3, 'rock', 'low'],
  ]);
  assert.deepEqual(world.foes.map(({ id }) => id), [4, 5, 6, 7]);
  step2(world, NEUTRAL);
  assert.deepEqual(world.visible, [6, 7]);
  for (const id of [6, 7]) {
    const foe = world.foes.find((candidate) => candidate.id === id);
    assert.ok(foe);
    assert.ok(cover.every(({ shape }) => crossing(soldier.pos, foe.pos, shape) === null));
  }

  for (const [blocker, hidden] of [[1, 4], [2, 5]] as const) {
    world.cover = cover.filter(({ id }) => id !== blocker);
    step2(world, NEUTRAL);
    assert.deepEqual(world.visible, [hidden, 6, 7]);
  }
  world.cover = [];
  step2(world, NEUTRAL);
  assert.deepEqual(world.visible, [4, 5, 6, 7]);
});
