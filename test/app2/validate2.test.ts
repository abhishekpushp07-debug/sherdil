import { deepStrictEqual, equal, match } from 'node:assert/strict';
import { test } from 'node:test';
import { checkIds, checkRefs, loadTables } from '../../tools/validate2.ts';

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

test('validate2: broken reference is reported', () => {
  const mission = { id: 1, enemies: { scout: 1 }, boss: null, radio: ['guide'] };
  const tables = {
    'ammo.json': { calibres: { small: {} } },
    'weapons.json': [{ id: 'gun', cal: 'small' }, { id: 'blade', cal: null }],
    'attachments.json': [{ id: 'sight', fits: ['gun'] }],
    'enemies.json': [{ id: 'scout', weapon: 'gun' }],
    'cover.json': { kinds: [{ id: 'crate', material: 'wood' }], materials: { wood: 0 } },
    'items.json': [{ id: 'medkit' }],
    'loot.json': { airdrop: ['medkit'] },
    'missions.json': [mission],
    'people.json': [{ id: 'guide' }],
    'bosses.json': [{ id: 'chief' }],
  };
  deepStrictEqual(checkRefs(tables), []);
  deepStrictEqual(checkRefs(loadTables()), []);
  const bad = (file: keyof typeof tables, value: unknown, field: string) => {
    const problems = checkRefs({ ...tables, [file]: value });
    equal(problems.length, 1);
    equal(problems[0]?.file, file);
    match(problems[0]!.message, new RegExp(field));
  };
  bad('attachments.json', [{ id: 'sight', fits: ['gun', 'ghost'] }], 'fits.*ghost');
  bad('enemies.json', [{ id: 'scout', weapon: 'ghost' }], 'weapon.*ghost');
  bad('weapons.json', [{ id: 'gun', cal: 'constructor' }], 'cal.*constructor');
  bad('cover.json', { ...tables['cover.json'], kinds: [{ id: 'crate', material: 'ghost' }] }, 'material.*ghost');
  bad('loot.json', { airdrop: ['medkit', 'ghost'] }, 'airdrop.*ghost');
  bad('missions.json', [{ ...mission, enemies: { ghost: 1 } }], 'enemies.*ghost');
  bad('missions.json', [{ ...mission, boss: 'guide' }], 'boss.*guide');
  bad('missions.json', [{ ...mission, radio: ['chief'] }], 'radio.*chief');
  bad('attachments.json', [{ id: 'sight', fits: 'gun' }], 'fits');
  bad('loot.json', { airdrop: null }, 'airdrop');
  bad('missions.json', [{ ...mission, radio: ['guide', null] }], 'radio');
  bad('missions.json', [{ ...mission, enemies: [] }], 'enemies');
});
