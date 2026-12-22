import assert from 'node:assert/strict';
import { test } from 'node:test';
import { noHaptics, type Buzz, type Haptics } from '../../src/platform/haptics.ts';

const moments: readonly Buzz[] = ['tap', 'hurt', 'boom'];

test('haptics: silent version does nothing', () => {
  const haptics: Haptics = noHaptics;
  for (const enabled of [false, true]) {
    assert.equal(haptics.setEnabled(enabled), undefined);
    for (const moment of moments) assert.equal(haptics.buzz(moment), undefined);
  }
});
