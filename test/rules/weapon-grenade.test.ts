import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { WEAPONS } from '../../src/core/data/arsenal.ts';

test('grenade: levels match design', () => {
  const text = readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8');
  const design = JSON.parse(text) as { weapons: { id: string; levels: unknown[] }[] };
  const grenade = design.weapons.find(({ id }) => id === 'grenade');
  assert.ok(grenade);
  assert.equal(grenade.levels.length, 8);
  assert.deepEqual(WEAPONS.grenade.levels, grenade.levels);
});
