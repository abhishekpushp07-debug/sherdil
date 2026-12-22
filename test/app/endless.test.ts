import assert from 'node:assert/strict';
import { test } from 'node:test';
import { lobbyView } from '../../src/app/endless.ts';
import { newSave } from '../../src/app/save.ts';

test('endless: lobby shows best time and empty rank', () => {
  const save = newSave();
  assert.deepEqual(lobbyView(save, null), { bestTime: '–', rank: '–' });
  save.endlessBest = 125.9;
  assert.deepEqual(lobbyView(save, null), { bestTime: '2:05', rank: '–' });
  assert.deepEqual(lobbyView(save, 7), { bestTime: '2:05', rank: '7' });
});
