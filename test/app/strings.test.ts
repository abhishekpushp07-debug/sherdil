// The first app-side test: the string table is complete. Later phases add their tests to this folder.
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { MISSIONS } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';

test('strings: every key has three non-empty entries', () => {
  for (const [key, row] of Object.entries(STRINGS)) { assert.equal(row.length, 3, key); for (const s of row) assert.ok(s.trim().length > 0, key); }
});
test('strings: every mission has a name, a brief and two radio lines', () => {
  for (const m of MISSIONS) for (const part of ['name', 'brief', 'start', 'mid']) assert.ok(STRINGS[`m${m.id}.${part}`], `m${m.id}.${part}`);
});

test('strings: screen.turn has three languages', () => {
  assert.deepEqual(STRINGS['screen.turn'], ['Phone seedha karo', 'फ़ोन सीधा करो', 'Turn your phone upright']);
});
