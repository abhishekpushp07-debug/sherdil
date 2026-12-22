import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { rngNew } from '../../src/core/rng.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';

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
  assert.deepEqual(world.soldier, { id: 0, pos: scenario.soldier, hp: 100, facing: 0, stance: 'stand' });
  assert.deepEqual(world.foes, scenario.foes.map((foe) => ({
    ...foe, hp: 100, facing: 0, stance: 'stand', posture: 'open', aiming: false, surrendered: false,
  })));
  assert.deepEqual(world.cover, scenario.cover);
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
  world.size.w = 61;
  world.foes.pop();
  world.items.pop();
  world.cover.pop();
  world.objectives?.pop();
  assert.equal(JSON.stringify(scenario), scenarioBefore);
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
