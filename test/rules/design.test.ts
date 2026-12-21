// Fast checks that the design tables and the code agree. Later phases add their own tests to this folder.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { WEAPONS, WEAPON_IDS } from '../../src/core/data/arsenal.ts';
import { ENEMIES, ENEMY_KINDS } from '../../src/core/data/enemies.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as { weapons: { id: string; levels: unknown[] }[]; enemies: { kind: string; hp: number }[] };

test('design: every weapon in the code is in design/data.json with the same levels', () => {
  for (const id of WEAPON_IDS) assert.deepEqual(design.weapons.find((w) => w.id === id)?.levels, WEAPONS[id].levels, id);
});
test('design: every enemy in the code is in design/data.json with the same health', () => {
  for (const k of ENEMY_KINDS) assert.equal(design.enemies.find((e) => e.kind === k)?.hp, ENEMIES[k].hp, k);
});
