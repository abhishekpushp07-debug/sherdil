import assert from 'node:assert/strict';
import { test } from 'node:test';
import { installSalt } from '../../src/platform/entropy.ts';

test('entropy: returns a 32 bit number', () => {
  const salt = installSalt((words) => {
    assert.equal(words.length, 1);
    words[0] = 0xfedcba98;
  });
  assert.equal(salt, 0xfedcba98);

  const deviceSalt = installSalt();
  assert.equal(deviceSalt, deviceSalt >>> 0);
});
