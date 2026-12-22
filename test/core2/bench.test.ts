import assert from 'node:assert/strict';
import { test } from 'node:test';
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
