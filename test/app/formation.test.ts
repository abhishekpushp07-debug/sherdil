import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SAATHI_ORDER } from '../../src/core/data/arsenal.ts';
import { BAND } from '../../src/render/draw.ts';

test('formation: four band colours differ and cover the complete squad', () => {
  assert.deepEqual(Object.keys(BAND).sort(), [...SAATHI_ORDER].sort());
  assert.equal(new Set(Object.values(BAND)).size, 4);
  for (const kind of SAATHI_ORDER) assert.match(BAND[kind], /^#[a-f0-9]{6}$/i);
});
