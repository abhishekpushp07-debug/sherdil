import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DEFAULT_COMFORT } from '../../src/render/comfort.ts';

test('comfort: defaults change nothing', () => {
  assert.deepEqual(DEFAULT_COMFORT, {
    lessShake: false, bigText: false, leftPause: false, holdSkip: 'normal', numbers: 'latin',
  });
});
