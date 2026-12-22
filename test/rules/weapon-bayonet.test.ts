import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { WEAPONS } from '../../src/core/data/arsenal.ts';

test('bayonet: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const bayonet = design.weapons.find(({ id }) => id === 'bayonet');
  assert.ok(bayonet);
  assert.equal(bayonet.levels.length, 8);
  assert.deepEqual(WEAPONS.bayonet.levels, bayonet.levels);
});
