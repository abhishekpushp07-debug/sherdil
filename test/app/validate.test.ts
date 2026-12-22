import assert from 'node:assert/strict';
import { test } from 'node:test';
import { MAX_WEAPON_LEVEL, WEAPONS } from '../../src/core/data/arsenal.ts';
import { checkWeapons, formatProblem, validateAll, type Problem } from '../../tools/validate-data.ts';

test('validate: clean data has no problems', () => {
  assert.deepEqual(validateAll(), []);

  const problem: Problem = { table: 'missions', id: 2, message: 'start lies\noutside the map' };
  assert.equal(formatProblem(problem), 'missions[2]: start lies outside the map');
});

test('validate: weapons have eight levels', () => {
  assert.deepEqual(checkWeapons(WEAPONS), []);
  const broken = {
    ...WEAPONS,
    insas: { ...WEAPONS.insas, levels: WEAPONS.insas.levels.slice(1) },
    lmg: { ...WEAPONS.lmg, levels: [...WEAPONS.lmg.levels, WEAPONS.lmg.levels.at(-1)!] },
  };
  assert.deepEqual(checkWeapons(broken), [
    { table: 'weapons', id: 'insas', message: `expected ${MAX_WEAPON_LEVEL} levels, found 7` },
    { table: 'weapons', id: 'lmg', message: `expected ${MAX_WEAPON_LEVEL} levels, found 9` },
  ]);
});
