import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { uniformColors } from '../../src/app/shop.ts';

test('uniform: equipped colours use the same jungle fallback as the portrait', () => {
  const save = newSave();
  const jungle = { body: '#4F6B3A', dark: '#34482A' };
  assert.deepEqual(uniformColors(save), jungle);
  save.wearing.uniform = 'snow';
  assert.deepEqual(uniformColors(save), { body: '#DDE3E8', dark: '#9AA6B2' });
  save.wearing.uniform = 'unknown';
  assert.deepEqual(uniformColors(save), jungle);
  assert.equal(save.wearing.uniform, 'unknown');
});
