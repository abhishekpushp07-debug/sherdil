import { deepStrictEqual, equal, match } from 'node:assert/strict';
import { test } from 'node:test';
import { checkIds, loadTables } from '../../tools/validate2.ts';

test('validate2: duplicate id is reported', () => {
  const bandage = { id: 'bandage' };
  const duplicate = checkIds({ 'items.json': [bandage, bandage] });
  equal(duplicate.length, 1);
  equal(duplicate[0]?.file, 'items.json');
  equal(duplicate[0]?.id, 'bandage');
  match(duplicate[0]!.message, /duplicate/);
  for (const row of [{}, null, [], { id: '   ' }, { id: false }, { id: 123 }]) {
    equal(checkIds({ 'items.json': [row] }).length, 1);
  }
  equal(checkIds({ 'items.json': {} }).length, 1);
  equal(checkIds({ 'ammo.json': [] }).length, 1);
  const mission = { id: 1 };
  equal(checkIds({ 'missions.json': [mission, mission] })[0]?.id, 1);
  equal(checkIds({ 'missions.json': [{ id: '1' }] }).length, 1);

  const tables = loadTables();
  deepStrictEqual(checkIds(tables), []);
  for (const [file, lists] of Object.entries({
    'ammo.json': ['types'], 'cover.json': ['kinds'], 'gear.json': ['gear', 'health'],
    'loot.json': ['tiers', 'containers'], 'films.json': ['endings'], 'scorecard.json': ['groups', 'factors'],
  })) {
    const data = Object.fromEntries(lists.map(key => [key, [bandage]]));
    deepStrictEqual(checkIds({ [file]: data }), []);
    for (const key of lists) {
      const problems = checkIds({ [file]: { ...data, [key]: [bandage, bandage] } });
      equal(problems.length, 1);
      match(problems[0]!.message, new RegExp(key));
    }
  }
});
