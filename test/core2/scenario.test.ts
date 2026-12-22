import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import type { CoverKind } from '../../src/core2/data/index.ts';
import type { Scenario2 } from '../../src/core2/scenario.ts';
import type { Cover } from '../../src/core2/types.ts';

test('scenario: cover outside the map is refused', async () => {
  const { checkScenario } = await import('../../src/core2/scenario.ts');
  const circle: Scenario2['cover'][number] = {
    id: 1, kind: 'rock',
    shape: { kind: 'circle', x: 2, y: 2, r: 2 },
  };
  const box: Scenario2['cover'][number] = { ...circle, id: 2, shape: { kind: 'box', x: 18, y: 18, w: 2, h: 2 } };
  const item = { id: 3, itemId: 'rounds', pos: { x: 20, y: 0 }, count: 1 };
  const foe: Scenario2['foes'][number] = {
    id: 4, kind: 'intruder', pos: { x: 0, y: 20 }, routine: { k: 'stand' },
  };
  const scenario: Scenario2 = {
    id: 'bounds',
    size: { w: 20, h: 20 },
    soldier: { x: 0.5, y: 0.5 },
    cover: [circle, box],
    items: [item],
    foes: [foe],
    objectives: [{ k: 'reach', pos: { x: 10, y: 10 }, r: 1 }],
  };
  assert.deepEqual(checkScenario(scenario), []);
  assert.deepEqual(checkScenario({ ...scenario, soldier: { x: 20, y: 0 } }), []);
  for (const size of [0, -1, NaN, Infinity]) {
    assert.deepEqual(checkScenario({ ...scenario, size: { w: size, h: 20 } }), ['Map has invalid dimensions']);
    assert.deepEqual(checkScenario({ ...scenario, size: { w: 20, h: size } }), ['Map has invalid dimensions']);
  }
  for (const soldier of [{ x: -0.01, y: 0 }, { x: 0, y: 20.01 }, { x: NaN, y: 0 }]) {
    assert.deepEqual(checkScenario({ ...scenario, soldier }), ['Soldier starts outside the map']);
  }
  assert.deepEqual(checkScenario({ ...scenario, cover: [
    { ...circle, shape: { kind: 'circle', x: 19, y: 2, r: 2 } }, box,
  ] }), ['Cover 1 is outside the map']);
  assert.deepEqual(checkScenario({ ...scenario, cover: [circle,
    { ...box, shape: { kind: 'box', x: 18, y: 18, w: 3, h: 2 } },
  ] }), ['Cover 2 is outside the map']);
  assert.deepEqual(checkScenario({ ...scenario, cover: [
    { ...circle, shape: { kind: 'circle', x: 2, y: 2, r: -1 } }, box,
  ] }), ['Cover 1 has invalid dimensions']);
  assert.deepEqual(checkScenario({ ...scenario, cover: [circle,
    { ...box, shape: { kind: 'box', x: 18, y: 18, w: 2, h: -1 } },
  ] }), ['Cover 2 has invalid dimensions']);
  assert.deepEqual(checkScenario({ ...scenario, cover: [
    { ...circle, shape: { kind: 'circle', x: 2, y: 2, r: 0 } },
  ] }), ['Cover 1 has invalid dimensions']);
  for (const { w, h } of [{ w: 0, h: 2 }, { w: 2, h: 0 }]) {
    assert.deepEqual(checkScenario({ ...scenario, cover: [
      { ...box, shape: { kind: 'box', x: 18, y: 18, w, h } },
    ] }), ['Cover 2 has invalid dimensions']);
  }
  assert.deepEqual(checkScenario({ ...scenario, items: [{ ...item, pos: { x: 20.01, y: 0 } }] }),
    ['Item 3 is outside the map']);
  assert.deepEqual(checkScenario({ ...scenario, items: [{ ...item, pos: { x: NaN, y: 0 } }] }),
    ['Item 3 is outside the map']);
  assert.deepEqual(checkScenario({ ...scenario, foes: [{ ...foe, pos: { x: 0, y: -0.01 } }] }),
    ['Foe 4 is outside the map']);
  assert.deepEqual(checkScenario({ ...scenario, foes: [foe, foe] }), ['Duplicate id 4']);
  assert.deepEqual(checkScenario({ ...scenario, foes: [{ ...foe, id: item.id }] }), ['Duplicate id 3']);
  assert.deepEqual(checkScenario({ ...scenario, soldier: { x: 2, y: 2 } }),
    ['Soldier starts inside cover 1']);
  assert.deepEqual(checkScenario({ ...scenario, soldier: { x: 18, y: 19 } }),
    ['Soldier starts inside cover 2']);
});

test('scenario: range is valid', async () => {
  const { checkScenario } = await import('../../src/core2/scenario.ts');
  const { SCENARIOS } = await import('../../src/core2/scenarios/index.ts');
  const { createWorld2 } = await import('../../src/core2/world.ts');
  const range = SCENARIOS.range();

  assert.equal(range.id, 'range');
  assert.deepEqual(range.size, { w: 60, h: 120 });
  assert.deepEqual(range.soldier, { x: 30, y: 110 });
  assert.deepEqual(range.foes.map(({ kind, pos, routine }) => ({ kind, pos, routine })),
    [95, 65, 20].map((y) => ({ kind: 'bandookchi', pos: { x: 30, y }, routine: { k: 'stand' } })));
  assert.deepEqual(range.items.map(({ itemId, pos, count }) => ({ itemId, pos, count })), [
    { itemId: 'bandage', pos: { x: 31, y: 110 }, count: 1 },
    { itemId: 'bandage', pos: { x: 29, y: 111 }, count: 1 },
  ]);
  assert.deepEqual(range.cover.map(({ kind, shape }) => ({ kind, shape })), [
    { kind: 'sandbag_wall', shape: { kind: 'box', x: 27, y: 107, w: 2, h: 0.6 } },
    { kind: 'hut_wall', shape: { kind: 'box', x: 40, y: 60, w: 4, h: 0.3 } },
  ]);
  assert.deepEqual(range.objectives, []);
  assert.deepEqual(checkScenario(range), []);
  const world = createWorld2(range, 7);
  assert.ok([...world.cover, ...world.items, ...world.foes].every(({ id }) => Number.isInteger(id) && id > 0));

  const { kinds }: { kinds: (Pick<Cover, 'height' | 'material' | 'hp'> & { id: string })[] } = JSON.parse(
    readFileSync(new URL('../../design2/cover.json', import.meta.url), 'utf8'),
  );
  for (const { kind, height, material, hp, shape } of world.cover) {
    assert.deepEqual({ id: kind, height, material, hp }, kinds.find(({ id }) => id === kind));
    assert.equal(shape.kind, 'box');
    for (const { pos } of range.foes) {
      const crossesX: boolean = shape.x <= range.soldier.x && range.soldier.x <= shape.x + shape.w;
      const overlapsY: boolean = shape.y <= range.soldier.y && pos.y <= shape.y + shape.h;
      assert.ok(!(crossesX && overlapsY), `${kind} blocks the sightline to y=${pos.y}`);
    }
  }
  assert.deepEqual(range.foes.map(({ pos }) => Math.hypot(pos.x - range.soldier.x, pos.y - range.soldier.y)),
    [15, 45, 90]);

  const anotherRange = SCENARIOS.range();
  assert.deepEqual(anotherRange, range);
  assert.notEqual(anotherRange, range);
  assert.notEqual(anotherRange.size, range.size);
  assert.notEqual(anotherRange.soldier, range.soldier);
  assert.notEqual(anotherRange.objectives, range.objectives);
  assert.notEqual(anotherRange.cover, range.cover);
  assert.notEqual(anotherRange.items, range.items);
  assert.notEqual(anotherRange.foes, range.foes);
  for (const [index, cover] of range.cover.entries()) {
    assert.notEqual(anotherRange.cover[index], cover);
    assert.notEqual(anotherRange.cover[index]?.shape, cover.shape);
  }
  for (const [index, item] of range.items.entries()) {
    assert.notEqual(anotherRange.items[index], item);
    assert.notEqual(anotherRange.items[index]?.pos, item.pos);
  }
  for (const [index, foe] of range.foes.entries()) {
    assert.notEqual(anotherRange.foes[index], foe);
    assert.notEqual(anotherRange.foes[index]?.pos, foe.pos);
    assert.notEqual(anotherRange.foes[index]?.routine, foe.routine);
  }
});

test('scenario: cover comes from known kinds', async () => {
  const { checkScenario } = await import('../../src/core2/scenario.ts');
  const { SCENARIOS } = await import('../../src/core2/scenarios/index.ts');
  const { createWorld2 } = await import('../../src/core2/world.ts');
  const range = SCENARIOS.range();
  const [sandbag, hut] = range.cover;
  assert.ok(sandbag && hut);
  assert.deepEqual(range.cover.map((entry) => Object.keys(entry).sort()), [['id', 'kind', 'shape'], ['id', 'kind', 'shape']]);
  const placed = createWorld2(range, 7);
  assert.deepEqual(placed.cover, [
    { ...sandbag, id: 1, height: 'low', material: 'sandbag', hp: 0 },
    { ...hut, id: 2, height: 'wall', material: 'thinwall', hp: 250 },
  ]);

  for (const kind of ['cloth_wall', 'constructor', '__proto__']) {
    const malformed: Scenario2 = { ...range, cover: [{ ...sandbag, kind: kind as CoverKind }] };
    assert.deepEqual(checkScenario(malformed), [`Cover 1 has unknown kind ${kind}`]);
    assert.throws(() => createWorld2(malformed, 7), /unknown kind/);
  }

  const mixed = {
    ...range,
    cover: [
      { kind: sandbag.kind, shape: sandbag.shape, hp: 999, height: 'wall', material: 'steel' },
      { ...hut, id: 85 },
      { kind: hut.kind, shape: hut.shape },
    ],
    items: range.items.map((item, index) => index === 0 ? { ...item, id: 105 } : item),
  };
  const before = structuredClone(mixed);
  assert.deepEqual(checkScenario(mixed), []);
  const first = createWorld2(mixed, 7);
  const repeat = createWorld2(mixed, 7);
  assert.deepEqual(first, repeat);
  assert.deepEqual(first.cover.map(({ id }) => id), [106, 85, 107]);
  assert.equal(first.nextId, 108);
  const [firstCover] = first.cover;
  assert.ok(firstCover);
  assert.deepEqual(firstCover, { ...placed.cover[0], id: 106 });
  firstCover.hp = 12;
  firstCover.shape.x = 0;
  assert.deepEqual(mixed, before);
  assert.deepEqual(repeat, createWorld2(mixed, 7));

  const exhausted = { ...mixed, cover: [{ ...hut, id: Number.MAX_SAFE_INTEGER }, { kind: hut.kind, shape: hut.shape }] };
  assert.throws(() => createWorld2(exhausted, 7), /entity ids/);
});
