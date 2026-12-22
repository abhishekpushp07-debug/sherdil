import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { WEAPONS } from '../../src/core/data/arsenal.ts';

test('insas: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const insas = design.weapons.find(({ id }) => id === 'insas');
  assert.ok(insas);
  assert.equal(insas.levels.length, 8);
  assert.deepEqual(WEAPONS.insas.levels, insas.levels);
});
