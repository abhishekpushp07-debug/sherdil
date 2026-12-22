import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { LANG_NAMES, STRINGS } from '../../src/core/data/strings.ts';
import { STILL_KEYS } from '../../src/render/stills.ts';

test('story izzat: no banned words', () => {
  const normalize = (text: string) => text.normalize('NFC').toLowerCase();
  const deny = new Set(readFileSync(new URL('../../docs/DENY_WORDS.txt', import.meta.url), 'utf8')
    .split(/\r?\n/).map(line => line.trim()).filter(line => line && !line.startsWith('#')).map(normalize));
  const violations = new Set<string>();

  assert.equal(STILL_KEYS.length, 11);
  for (const key of STILL_KEYS) {
    const lines = STRINGS[key];
    assert.ok(lines, key);
    assert.equal(lines.length, LANG_NAMES.length, key);
    for (const [lang, line] of lines.entries()) {
      const words = normalize(line).match(/[\p{L}\p{M}\p{N}_]+/gu) ?? [];
      for (const word of words) if (deny.has(word)) violations.add(`${key} (${LANG_NAMES[lang]}): ${word}`);
    }
  }
  assert.equal(violations.size, 0, [...violations].join('\n'));
});
