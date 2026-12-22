import assert from 'node:assert/strict';
import { test } from 'node:test';
import recipes from '../../design/music.json' with { type: 'json' };
import { envelope, makeLoop, TRACKS } from '../../src/audio/music.ts';
import type { NoteEvent, TrackName } from '../../src/audio/music.ts';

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

test('music: ladai drum and bass positions', () => {
  const { events } = makeLoop('ladai', 71);
  const drums = events.filter(event => event.kind === 'drum');
  assert.deepEqual(drums.map(event => event.beat), Array.from({ length: 64 }, (_, beat) => beat));
  const bass = events.filter(event => event.kind === 'bass');
  assert.deepEqual(bass.map(event => event.beat), Array.from({ length: 32 }, (_, note) => note * 2));
  assert.ok(bass.every(note => TRACKS.ladai.notes.includes(note.hz)));
});

test('music: ladai pluck changes at bar 8', () => {
  for (const seed of [0, 1, 71, 72, 1999]) {
    const plucks = makeLoop('ladai', seed).events.filter(event => event.kind === 'pluck');
    assert.ok(plucks.every(note => TRACKS.ladai.notes.includes(note.hz)));
    const bar = (index: number) => plucks.filter(note => Math.floor(note.beat / 4) === index)
      .map(note => ({ beat: note.beat % 4, hz: note.hz }));
    assert.ok(bar(0).length > 0);
    assert.equal(bar(0).length, bar(8).length);
    assert.notDeepEqual(bar(0), bar(8));
    for (let i = 1; i < 8; i++) {
      assert.deepEqual(bar(i), bar(0));
      assert.deepEqual(bar(i + 8), bar(8));
    }
  }
});

test('music: raat has no drum and spaced notes', () => {
  for (const seed of [0, 1, 71, 1999]) {
    const loop = makeLoop('raat', seed);
    assert.ok(loop.events.every(event => event.kind === 'hold' || event.kind === 'high'));
    const pulse = loop.events.filter(event => event.kind === 'hold');
    assert.deepEqual(pulse.map(note => note.beat), Array.from({ length: 16 }, (_, i) => i * 4));
    const high = loop.events.filter(event => event.kind === 'high');
    assert.ok(high.length > 1);
    for (const [i, note] of high.entries()) {
      const nextBeat = high[i + 1]?.beat ?? high[0]!.beat + loop.beats;
      assert.ok(nextBeat - note.beat >= 6);
      assert.ok(TRACKS.raat.notes.includes(note.hz / 2));
    }
  }
});

test('music: sarhad adds two ticks per beat', () => {
  const border = makeLoop('sarhad', 71);
  assert.deepEqual(border.events.filter(note => note.kind === 'tick').map(note => note.beat),
    Array.from({ length: 128 }, (_, i) => i / 2));
  const battle = makeLoop('ladai', 71);
  const rhythm = (notes: typeof battle.events) => notes.filter(note => note.kind !== 'tick')
    .map(({ kind, beat, length }) => ({ kind, beat, length }));
  assert.deepEqual(rhythm(border.events), rhythm(battle.events));
  for (const note of border.events) {
    if ('hz' in note) assert.ok(TRACKS.sarhad.notes.includes(note.hz));
  }
});

test('music: commander drum, bass and fast pluck', () => {
  const steady = makeLoop('commander', 71, false);
  const fast = makeLoop('commander', 71, true);
  assert.deepEqual(steady.events.filter(note => note.kind === 'drum').map(note => note.beat),
    Array.from({ length: 128 }, (_, i) => i / 2));
  assert.deepEqual(steady.events.filter(note => note.kind === 'bass').map(note => note.beat),
    Array.from({ length: 64 }, (_, beat) => beat));
  const withoutPluck = (notes: typeof steady.events) => notes.filter(note => note.kind !== 'pluck');
  assert.deepEqual(withoutPluck(steady.events), withoutPluck(fast.events));
  const pluckCount = (notes: typeof steady.events) => notes.filter(note => note.kind === 'pluck').length;
  assert.ok(pluckCount(steady.events) > 0);
  assert.equal(pluckCount(fast.events), 2 * pluckCount(steady.events));
  for (const note of fast.events) {
    if ('hz' in note) assert.ok(TRACKS.commander.notes.includes(note.hz));
  }
});

test('music: jeet rises once', () => {
  const loop = makeLoop('jeet', 71);
  assert.equal(loop.once, true);
  assert.ok(loop.beats > 4 && loop.beats < 64);
  const holds = loop.events.filter(note => note.kind === 'hold');
  assert.equal(holds.length, loop.events.length);
  assert.deepEqual(holds.map(note => note.hz), TRACKS.jeet.notes);
  assert.ok(holds.every((note, i) => note.beat === i && note.beat + note.length === loop.beats));
  for (const name of Object.keys(TRACKS) as TrackName[]) {
    if (name !== 'jeet') assert.equal(makeLoop(name, 71).once, false, name);
  }
});

test('music: envelope starts and ends near zero', () => {
  const kinds: NoteEvent['kind'][] = ['hold', 'flute', 'drum', 'bass', 'pluck', 'tick', 'high'];
  for (const kind of kinds) {
    for (const seconds of [0.006, 0.05, 0.6, 10]) {
      const shape = envelope(kind, seconds);
      assert.ok(shape.attack > 0 && shape.release > 0 && shape.peak > 0 && shape.peak < 0.2);
      assert.ok(shape.attack + shape.release <= seconds + 1e-12, kind);
    }
  }
  assert.ok(envelope('hold', 3).attack > envelope('flute', 3).attack);
  assert.ok(envelope('hold', 3).attack > envelope('drum', 3).attack);
  assert.ok(envelope('pluck', 3).attack < envelope('bass', 3).attack);
});
