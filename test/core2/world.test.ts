import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { rngNew } from '../../src/core/rng.ts';
import { COVER_KINDS } from '../../src/core2/data/index.ts';
import type { Scenario2 } from '../../src/core2/scenario.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';

function expectedCover(scenario: Scenario2) {
  return scenario.cover.map(({ id, kind, shape }) => ({ id, kind, shape, ...COVER_KINDS[kind] }));
}

test('world: createWorld2 places the scenario', async () => {
  const { createWorld2 } = await import('../../src/core2/world.ts');
  const { FOE_HP } = await import('../../src/core2/data/index.ts');
  const scenario = SCENARIOS.range();
  const [first] = scenario.foes;
  assert.ok(first);
  first.routine = { k: 'patrol', points: [{ x: 30, y: 95 }, { x: 32, y: 95 }] };
  scenario.objectives.push({ k: 'reach', pos: { x: 30, y: 20 }, r: 2 });
  const scenarioBefore = JSON.stringify(scenario);

  const world = createWorld2(scenario, 7);
  const repeat = createWorld2(scenario, 7);
  assert.deepEqual(world, repeat);
  assert.equal(world.scenarioId, scenario.id);
  assert.equal(world.seed, 7);
  assert.deepEqual(world.rng, rngNew(7));
  assert.notEqual(world.rng, repeat.rng);
  assert.deepEqual(createWorld2(scenario, 8).rng, rngNew(8));
  assert.equal(world.tick, 0);
  assert.equal(world.status, 'playing');
  assert.deepEqual(world.size, scenario.size);
  assert.deepEqual(world.soldier, {
    id: 0, pos: scenario.soldier, hp: 100, facing: 0, stance: 'stand', stamina: 100, lockTicks: 0,
    gun: { id: 'insas', mode: 'burst', bloom: 0, cooldown: 0, mag: 20 },
    hand: 'long0',
    stowed: {
      long0: null, long1: null, khukri: null,
      side: { id: 'pistol', mode: 'single', bloom: 0, cooldown: 0, mag: 13 },
    },
    aim: { target: null, settle: 0 },
    ammo: { '9mm': 26, '5.56': 90, '7.62': 0, '12b': 0, '.338': 0, '40mm': 0, '84mm': 0 },
  });
  assert.deepEqual(world.foes, scenario.foes.map((foe) => ({
    ...foe, hp: 100, facing: 0, stance: 'stand', posture: 'open', aiming: false, surrendered: false,
  })));
  assert.deepEqual(world.cover, expectedCover(scenario));
  assert.deepEqual(world.items, scenario.items);
  assert.deepEqual(world.objectives, scenario.objectives);
  assert.deepEqual([world.civilians, world.zones, world.events], [[], [], []]);

  const [foe] = world.foes;
  const [cover] = world.cover;
  const [item] = world.items;
  const [objective] = world.objectives ?? [];
  assert.ok(foe?.routine?.k === 'patrol' && cover && item && objective);
  const [point] = foe.routine.points;
  assert.ok(point);
  foe.pos.x = 31;
  foe.hp = 10;
  point.x = 31;
  foe.routine.points.pop();
  cover.shape.x = 26;
  item.pos.y = 109;
  objective.pos.y = 21;
  world.soldier.pos.y = 109;
  world.soldier.stamina = 40;
  world.soldier.lockTicks = 3;
  const { ammo, gun, stowed } = world.soldier;
  assert.ok(gun && stowed?.side && repeat.soldier.gun && repeat.soldier.stowed?.side);
  assert.notEqual(gun, repeat.soldier.gun);
  assert.notEqual(stowed, repeat.soldier.stowed);
  assert.notEqual(stowed.side, repeat.soldier.stowed.side);
  gun.mag = 15;
  stowed.side.mag = 3;
  assert.ok(ammo && repeat.soldier.ammo);
  assert.notEqual(ammo, repeat.soldier.ammo);
  ammo['5.56'] = 40;
  ammo['12b'] = 2;
  world.size.w = 61;
  world.foes.pop();
  world.items.pop();
  world.cover.pop();
  world.objectives?.pop();
  assert.equal(JSON.stringify(scenario), scenarioBefore);
  assert.equal(repeat.soldier.stamina, 100);
  assert.equal(repeat.soldier.lockTicks, 0);
  assert.equal(repeat.soldier.gun.mag, 20);
  assert.equal(repeat.soldier.stowed.side.mag, 13);
  assert.equal(repeat.soldier.ammo['5.56'], 90);
  assert.equal(repeat.soldier.ammo['12b'], 0);
  assert.equal(createWorld2(scenario, 7).soldier.ammo?.['5.56'], 90);
  assert.deepEqual(repeat, createWorld2(scenario, 7));

  const enemies: { id: string; hp: number }[] = JSON.parse(
    readFileSync(new URL('../../design2/enemies.json', import.meta.url), 'utf8'),
  );
  assert.equal(enemies.length, 12);
  assert.deepEqual(FOE_HP, Object.fromEntries(enemies.map(({ id, hp }) => [id, hp])));
  const roster = createWorld2({ ...scenario, foes: enemies.map(({ id }, index) => ({
    ...first, id: first.id + index, kind: id,
  })) }, 7);
  assert.deepEqual(roster.foes.map(({ hp }) => hp), enemies.map(({ hp }) => hp));

  assert.throws(() => createWorld2({ ...scenario, foes: [{ ...first, kind: 'toString' }] }, 7), /Unknown foe kind.*toString/);
  assert.throws(() => createWorld2({ ...scenario, foes: [{ ...first, id: 0 }] }, 7), /reserved soldier id 0/);
  assert.throws(() => createWorld2({ ...scenario, soldier: { x: -1, y: 0 } }, 7), /Soldier starts outside the map/);
});

test('world: new ids are unique and repeatable', async () => {
  const { addFoe, addItem, createWorld2 } = await import('../../src/core2/world.ts');
  const item = { itemId: 'bandage', pos: { x: 31, y: 111 }, count: 1 };
  const foe = {
    kind: 'dhaava', pos: { x: 31, y: 90 }, routine: { k: 'patrol' as const, points: [{ x: 32, y: 90 }] },
  };

  for (const group of ['cover', 'items', 'foes'] as const) {
    const scenario = SCENARIOS.range();
    const [entity] = scenario[group];
    assert.ok(entity);
    entity.id = 500;
    const worlds = [createWorld2(scenario, 7), createWorld2(scenario, 7)];

    for (const world of worlds) {
      assert.equal(world.nextId, 501);
      assert.equal(addItem(world, item), 501);
      const gone = addFoe(world, foe);
      assert.equal(gone, 502);
      assert.equal(world.foes.pop()?.id, gone);
      assert.throws(() => addFoe(world, { ...foe, kind: 'toString' }), /Unknown foe kind.*toString/);
      assert.equal(world.nextId, 503);
      assert.equal(addItem(world, item), 503);
      assert.equal(addFoe(world, foe), 504);
      assert.equal(world.nextId, 505);
      const ids = [world.soldier.id, ...[...world.cover, ...world.items, ...world.foes].map(({ id }) => id)];
      assert.equal(new Set(ids).size, ids.length);

      const addedItem = world.items.find(({ id }) => id === 503);
      const addedFoe = world.foes.find(({ id }) => id === 504);
      assert.ok(addedItem && addedFoe?.routine?.k === 'patrol');
      assert.deepEqual(addedItem, { ...item, id: 503 });
      assert.equal(addedFoe.hp, 90);
      assert.deepEqual(addedFoe.pos, foe.pos);
      assert.deepEqual(addedFoe.routine, foe.routine);
      assert.notEqual(addedItem.pos, item.pos);
      assert.notEqual(addedFoe.pos, foe.pos);
      assert.notEqual(addedFoe.routine.points, foe.routine.points);
      assert.notEqual(addedFoe.routine.points[0], foe.routine.points[0]);
    }
    assert.deepEqual(worlds[0], worlds[1]);
  }

  const limit = SCENARIOS.range();
  const [cover] = limit.cover;
  assert.ok(cover);
  cover.id = Number.MAX_SAFE_INTEGER - 1;
  const world = createWorld2(limit, 7);
  assert.equal(addItem(world, item), Number.MAX_SAFE_INTEGER);
  assert.throws(() => addFoe(world, foe), /entity ids/);
  assert.throws(() => addItem(world, item), /entity ids/);
  assert.equal(world.items.at(-1)?.id, Number.MAX_SAFE_INTEGER);
});

test('world: cover fixtures expand and keep their ids', async () => {
  const { createWorld2 } = await import('../../src/core2/world.ts');
  const { crowdScenario } = await import('../../tools/bench2.ts');
  const range = SCENARIOS.range();
  for (const scenario of [range, crowdScenario()]) {
    const world = createWorld2(scenario, 7);
    assert.ok(world.cover.length > 0);
    assert.deepEqual(world.cover, expectedCover(scenario));
    const ids = [...world.cover, ...world.items, ...world.foes].map(({ id }) => id);
    assert.ok(ids.every((id) => Number.isSafeInteger(id) && id > 0));
    assert.equal(new Set(ids).size, ids.length);
  }

  const [cover] = range.cover;
  const [item] = range.items;
  assert.ok(cover && item);
  for (const [id, error] of [
    [item.id, /Duplicate id/], [0, /reserved soldier id 0/], [NaN, /invalid entity id NaN/],
  ] as const) {
    assert.throws(() => createWorld2({ ...range, cover: [{ ...cover, id }] }, 7), error);
  }
});
