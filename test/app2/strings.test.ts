import assert from 'node:assert/strict';
import { test } from 'node:test';
import { STRINGS, tr } from '../../src/core/data/strings.ts';

test('strings: fire controls exist in three languages', () => {
  const expected = {
    'fire.hold': ['Goli roko', 'गोली रोको', 'Hold fire'],
    'fire.free': ['Goli chalao', 'गोली चलाओ', 'Resume fire'],
    'fire.single': ['Ek-ek goli', 'एक-एक गोली', 'Single'],
    'fire.burst': ['Burst mode', 'बर्स्ट', 'Burst'],
    'fire.auto': ['Auto mode', 'ऑटो', 'Auto'],
  } as const;
  for (const [key, labels] of Object.entries(expected)) {
    assert.deepEqual(STRINGS[key], labels, key);
    for (const lang of [0, 1, 2] as const) {
      assert.equal(tr(lang)(key), labels[lang], key);
    }
  }
});
