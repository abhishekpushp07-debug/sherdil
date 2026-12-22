import assert from 'node:assert/strict';
import { test } from 'node:test';
import recipes from '../../design/music.json' with { type: 'json' };
import { makeLoop, TRACKS } from '../../src/audio/music.ts';

test('music: six tracks with speed and notes', () => {
  assert.deepEqual(Object.keys(TRACKS), ['chowki', 'ladai', 'raat', 'sarhad', 'commander', 'jeet']);
  assert.deepEqual(Object.values(TRACKS), recipes);
  for (const { bpm, notes } of Object.values(TRACKS)) {
    assert.ok(Number.isFinite(bpm) && bpm > 0);
    assert.ok(notes.length >= 4 && notes.every(note => Number.isFinite(note) && note > 0));
  }
});

test('music: chowki is the same for the same seed', () => {
  const loop = makeLoop('chowki', 71);
  assert.deepEqual(loop, makeLoop('chowki', 71));
  assert.notDeepEqual(loop, makeLoop('chowki', 72));
  assert.equal(loop.beats, 64);
  assert.equal(loop.events.filter(event => event.kind === 'hold').length, 1);
  assert.ok(loop.events.every(event => event.beat >= 0 && event.beat < loop.beats));
  const flute = loop.events.filter(event => event.kind === 'flute');
  assert.ok(flute.every(note => TRACKS.chowki.notes.includes(note.hz) && Number.isInteger(note.beat)));
  const emptyBeats = flute.map((note, index) => {
    const next = flute[index + 1]?.beat ?? flute[0]!.beat + loop.beats;
    return next - note.beat;
  });
  assert.ok(emptyBeats.filter(gap => gap >= 5).length >= 4);
});
