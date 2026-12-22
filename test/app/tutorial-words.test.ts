import assert from 'node:assert/strict';
import test from 'node:test';
import { ENEMY_KINDS } from '../../src/core/data/enemies.ts';
import { STRINGS } from '../../src/core/data/strings.ts';

function checkWords(key: string, maxLength = Infinity): void {
  const lines = STRINGS[key];
  assert.ok(lines, key);
  assert.equal(lines.length, 3, key);
  for (const line of lines) {
    assert.ok(line.trim(), key);
    assert.ok(line.length <= maxLength, `${key}: ${line}`);
  }
}

test('tutorial: the first four enemy lines have three languages', () => {
  for (const kind of ['sipahi', 'tez', 'bhaari', 'bunker']) checkWords(`foe.${kind}`, 59);
});

test('tutorial: every enemy kind has a counter line', () => {
  for (const kind of ENEMY_KINDS) checkWords(`foe.${kind}`, 59);
});

test('tutorial: the four lines have three languages', () => {
  for (const key of ['tut.move', 'tut.josh', 'tut.cover', 'tut.red']) checkWords(key);
  for (const kind of ENEMY_KINDS) checkWords(`foe.${kind}`);
});
