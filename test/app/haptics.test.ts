import assert from 'node:assert/strict';
import { test } from 'node:test';
import { noHaptics, webHaptics, type Buzz, type Haptics } from '../../src/platform/haptics.ts';

const moments: readonly Buzz[] = ['tap', 'hurt', 'boom'];

test('haptics: silent version does nothing', () => {
  const haptics: Haptics = noHaptics;
  for (const enabled of [false, true]) {
    assert.equal(haptics.setEnabled(enabled), undefined);
    for (const moment of moments) assert.equal(haptics.buzz(moment), undefined);
  }
});

test('haptics: vibrate sends a length', () => {
  const lengths: number[] = [];
  const haptics = webHaptics((length) => { lengths.push(length); });
  for (const moment of moments) haptics.buzz(moment);
  assert.deepEqual(lengths, [10, 40, 70]);
});

test('haptics: off means silent', () => {
  const lengths: number[] = [];
  const haptics = webHaptics((length) => { lengths.push(length); });
  haptics.setEnabled(false);
  for (const moment of moments) haptics.buzz(moment);
  assert.deepEqual(lengths, []);

  haptics.setEnabled(true);
  haptics.buzz('hurt');
  assert.deepEqual(lengths, [40]);

  const rejected = webHaptics(() => { throw new Error('Vibration unavailable'); });
  assert.doesNotThrow(() => rejected.buzz('boom'));
  assert.equal(webHaptics(), noHaptics);
});
