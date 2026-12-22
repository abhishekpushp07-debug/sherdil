import assert from 'node:assert/strict';
import { test } from 'node:test';
import recipes from '../../design/music.json' with { type: 'json' };
import { TRACKS } from '../../src/audio/music.ts';

test('music: six tracks with speed and notes', () => {
  assert.deepEqual(Object.keys(TRACKS), ['chowki', 'ladai', 'raat', 'sarhad', 'commander', 'jeet']);
  assert.deepEqual(Object.values(TRACKS), recipes);
  for (const { bpm, notes } of Object.values(TRACKS)) {
    assert.ok(Number.isFinite(bpm) && bpm > 0);
    assert.ok(notes.length >= 4 && notes.every(note => Number.isFinite(note) && note > 0));
  }
});
