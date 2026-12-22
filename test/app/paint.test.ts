import assert from 'node:assert/strict';
import { test } from 'node:test';
import * as draw from '../../src/render/draw.ts';
import * as paint from '../../src/render/paint.ts';
import * as primitives from '../../src/render/primitives.ts';

test('paint: draw re-exports the helpers', () => {
  for (const name of ['PAL', 'box', 'disc', 'hash', 'line', 'text'] as const) {
    assert.equal(draw[name], paint[name], name);
    assert.equal(primitives[name], paint[name], name);
  }
});
