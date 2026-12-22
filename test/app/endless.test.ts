import assert from 'node:assert/strict';
import { test } from 'node:test';
import { lobbyView } from '../../src/app/endless.ts';
import { newSave } from '../../src/app/save.ts';
import { SCREENS } from '../../src/app/screens.ts';
import { VIEW } from '../../src/core/data/arsenal.ts';
import { STRINGS } from '../../src/core/data/strings.ts';

test('endless: lobby shows best time and empty rank', () => {
  const save = newSave();
  assert.deepEqual(lobbyView(save, null), { bestTime: '–', rank: '–' });
  save.endlessBest = 125.9;
  assert.deepEqual(lobbyView(save, null), { bestTime: '2:05', rank: '–' });
  assert.deepEqual(lobbyView(save, 7), { bestTime: '2:05', rank: '7' });
});

test('endless: lobby screen keys exist', () => {
  for (const key of ['endless.best', 'endless.rank', 'endless.offer']) {
    assert.equal(STRINGS[key]?.length, 3);
    assert.ok(STRINGS[key]?.every(label => label.trim().length > 0), key);
  }
  const lobby = SCREENS.find(screen => screen.id === 'endless');
  assert.ok(lobby);
  assert.equal(lobby.elements.length, 5);
  for (const { x, y, w, h } of lobby.elements) {
    assert.ok(w > 0 && h > 0 && x >= 0 && y >= 0 && x + w <= VIEW.w && y + h <= VIEW.h);
  }
});
