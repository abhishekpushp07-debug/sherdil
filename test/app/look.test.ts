import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DEFAULT_LOOK } from '../../src/render/look.ts';
import { PAL } from '../../src/render/paint.ts';

test('look: default is jungle, steel and standard', () => {
  assert.deepEqual(DEFAULT_LOOK, {
    body: '#4F6B3A', dark: '#34482A', gun: '#22262B', helmet: 'standard', patch: false,
  });
  assert.equal(DEFAULT_LOOK.body.toLowerCase(), PAL.olive);
  assert.equal(DEFAULT_LOOK.dark.toLowerCase(), PAL.oliveDark);
  assert.equal(DEFAULT_LOOK.gun.toLowerCase(), PAL.gun);
});
