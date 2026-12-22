import assert from 'node:assert/strict';
import { test } from 'node:test';
import table from '../../design/medals.json' with { type: 'json' };
import { countRun, MEDAL_IDS, medalMissions, MEDALS, runFacts } from '../../src/app/medals.ts';
import { decodeSave, newSave, validate } from '../../src/app/save.ts';

test('medals table: 46 unique ids and positive coins', () => {
  assert.equal(MEDALS.length, 46);
  assert.equal(new Set(MEDAL_IDS).size, 46);
  assert.deepEqual(MEDAL_IDS, table.map(row => row.id));
  assert.deepEqual(MEDALS, table);
  for (const { name, how, coins } of MEDALS) {
    assert.ok(name.trim() && how.trim());
    assert.ok(Number.isSafeInteger(coins) && coins > 0);
  }
});

test('medals save: an old save loads with empty star lists', () => {
  const original = { ...newSave(), stars: { 3: 3 }, coins: 215 };
  const legacy = { ...original, marks: undefined };
  const loaded = decodeSave(JSON.stringify(legacy));
  assert.equal(loaded.kind, 'ok');
  assert.deepEqual(loaded.save, original);
  const empty = { quickMissions: [], healthyMissions: [] };
  assert.deepEqual(medalMissions(loaded.save), empty);
  assert.deepEqual(medalMissions(validate(legacy, original.updatedAt)), empty);
  const marks = {
    12: { quick: true, healthy: true }, 2: { quick: false, healthy: true },
    21: { quick: true, healthy: true }, 4: { quick: true, healthy: 'bad' },
  };
  const valid = validate({ ...legacy, marks }, original.updatedAt);
  assert.deepEqual(medalMissions(valid), { quickMissions: [12], healthyMissions: [2,12] });
});

test('medals count: the same mission is recorded only once', () => {
  const save = newSave();
  save.totals.kills = save.totals.byKind.tez = 9;
  const before = structuredClone(save);
  const win = runFacts({ mission: 4, won: true, quick: true, kills: 10, byKind: { tez: 10 } });
  const first = countRun(save, win);
  assert.deepEqual(save, before);
  assert.deepEqual(medalMissions(first), { quickMissions: [4], healthyMissions: [] });
  const improved = countRun(first, runFacts({ mission: 4, won: true, healthy: true }));
  assert.deepEqual(medalMissions(improved), { quickMissions: [4], healthyMissions: [4] });
  assert.deepEqual(improved.totals, before.totals);
  assert.deepEqual(countRun(improved, win), improved);
  assert.deepEqual(countRun(save, { ...win, won: false }), before);
  assert.deepEqual(countRun(save, { ...win, mission: 21 }), before);
  assert.deepEqual(countRun(save, { kind: 'claim' }), before);
  assert.deepEqual(countRun(save, { kind: 'tribute' }), before);
});
