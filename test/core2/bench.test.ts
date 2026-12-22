import assert from 'node:assert/strict';
import { test } from 'node:test';
import { rnd, rngNew } from '../../src/core/rng.ts';
import { COVER_KINDS } from '../../src/core2/data/index.ts';
import { checkScenario } from '../../src/core2/scenario.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('bench: the crowd has 200 foes and 400 items', async () => {
  const { crowdScenario } = await import('../../tools/bench2.ts');
  const crowd = crowdScenario();
  const repeat = crowdScenario();
  assert.deepEqual(crowd.size, { w: 400, h: 600 });
  assert.equal(crowd.foes.length, 200);
  assert.equal(crowd.items.length, 400);
  assert.equal(crowd.cover.length, 150);
  assert.deepEqual(checkScenario(crowd), []);
  assert.deepEqual(repeat, crowd);

  const world = createWorld2(crowd, 7);
  const placed = [...world.foes, ...world.items, ...world.cover];
  assert.ok(placed.every(({ id }) => Number.isSafeInteger(id) && id > 0));
  assert.equal(new Set(placed.map(({ id }) => id)).size, placed.length);
  const suppliesAndFoes = [...crowd.items, ...crowd.foes];
  assert.ok(suppliesAndFoes.every(({ pos }) => pos.y <= crowd.soldier.y - 20));
  assert.equal(new Set(suppliesAndFoes.map(({ pos }) => `${pos.x},${pos.y}`)).size, suppliesAndFoes.length);
  assert.ok(crowd.items.every(({ itemId, count }) => itemId === 'bandage' && count === 1));
  assert.equal(world.foes.length, 200);
  assert.equal(world.items.length, 400);
  assert.equal(world.cover.length, 150);

  const [foe] = crowd.foes;
  const [item] = crowd.items;
  const [cover] = crowd.cover;
  assert.ok(foe && item && cover);
  foe.pos.x = -1;
  item.pos.x = -1;
  cover.shape.x = -1;
  crowd.size.w = -1;
  crowd.soldier.x = -1;
  crowd.foes.pop();
  assert.deepEqual(crowdScenario(), repeat);
  assert.deepEqual(checkScenario(repeat), []);
});

test('bench: crowd placements use cover kinds', async () => {
  const { crowdScenario } = await import('../../tools/bench2.ts');
  const crowd = crowdScenario();
  const rng = rngNew(7);
  // The existing 200 foes and 400 items each draw two coordinates before the cover.
  for (let draw = 0; draw < 1200; draw++) rnd(rng);
  const expected = Array.from({ length: 150 }, (_, index) => ({
    id: 601 + index,
    kind: 'sandbag_wall',
    shape: { kind: 'box', x: rnd(rng) * 398, y: rnd(rng) * 560, w: 2, h: 0.6 },
  }));
  assert.deepEqual([crowd.foes.length, crowd.items.length, crowd.cover.length], [200, 400, 150]);
  assert.deepEqual(crowd.cover, expected);
  assert.deepEqual(checkScenario(crowd), []);

  const world = createWorld2(crowd, 7);
  assert.deepEqual(world.cover, expected.map((placement) => ({ ...placement, ...COVER_KINDS.sandbag_wall })));
  const ids = [...world.foes, ...world.items, ...world.cover].map(({ id }) => id);
  assert.deepEqual(ids, Array.from({ length: 750 }, (_, index) => index + 1));
  assert.equal(world.nextId, 751);
});
