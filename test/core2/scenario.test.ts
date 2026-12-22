import assert from 'node:assert/strict';
import { test } from 'node:test';
import type { Scenario2 } from '../../src/core2/scenario.ts';
import type { Cover } from '../../src/core2/types.ts';

test('scenario: cover outside the map is refused', async () => {
  const { checkScenario } = await import('../../src/core2/scenario.ts');
  const circle: Cover = {
    id: 1, kind: 'rock', height: 'high', material: 'stone', hp: 100,
    shape: { kind: 'circle', x: 2, y: 2, r: 2 },
  };
  const box: Cover = { ...circle, id: 2, shape: { kind: 'box', x: 18, y: 18, w: 2, h: 2 } };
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
