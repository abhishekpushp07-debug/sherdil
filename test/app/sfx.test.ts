import assert from 'node:assert/strict';
import { test } from 'node:test';
import design from '../../design/sfx.json' with { type: 'json' };
import { RECIPES, SFX_NAMES } from '../../src/audio/sfx.ts';

test('sfx: table has forty recipes', () => {
  assert.equal(SFX_NAMES.length, 40);
  assert.equal(new Set(SFX_NAMES).size, 40);
  assert.deepEqual(SFX_NAMES, design.map(({ name }) => name));
  assert.deepEqual(Object.keys(RECIPES), [...SFX_NAMES]);
  assert.deepEqual(SFX_NAMES.map(name => RECIPES[name]), design);
});
