import assert from 'node:assert/strict';
import { test } from 'node:test';
import recipes from '../../design/sfx.json' with { type: 'json' };
import { saathiSound } from '../../src/audio/sfx.ts';
import { SAATHI_ORDER } from '../../src/core/data/arsenal.ts';

test('sound: saathi mapping', () => {
  assert.deepEqual(SAATHI_ORDER.map(saathiSound), ['fire', null, 'fire_lmg', 'fire']);
  for (const kind of SAATHI_ORDER) {
    const sound = saathiSound(kind);
    if (sound !== null) assert.ok(recipes.some(recipe => recipe.name === sound), kind);
  }
});
