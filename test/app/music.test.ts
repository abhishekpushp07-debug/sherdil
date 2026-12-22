import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import recipes from '../../design/music.json' with { type: 'json' };
import { envelope, makeLoop, musicNew, musicTick, notesDue, playNote, setDuck, setMusicOn, setTrack, startMusic, stopMusic, TRACKS }
  from '../../src/audio/music.ts';
import type { NoteEvent, TrackName } from '../../src/audio/music.ts';
import { fakeAudio } from './fake-music.ts';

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

test('music: a note creates the right sound source', () => {
  const fake = fakeAudio();
  const { context, oscillators, noiseSources, gains, filters, buffers } = fake;
  const output = context.destination;
  let ended = 0;
  const flute = playNote(context, output, { kind: 'flute', beat: 0, length: 2, strength: 1, hz: 262 }, 3, 0.3, () => ended++);
  assert.ok(flute);
  assert.equal(oscillators[0]?.type, 'sine');
  assert.deepEqual(oscillators[0]?.frequency.points, [{ kind: 'set', value: 262, time: 3 }]);
  assert.deepEqual(oscillators[0]?.starts, [3]);
  assert.deepEqual(oscillators[0]?.stops, [3.6]);
  assert.deepEqual(gains[0]?.gain.points[0], { kind: 'set', value: 0, time: 3 });
  assert.deepEqual(gains[0]?.gain.points.at(-1), { kind: 'linear', value: 0, time: 3.6 });
  oscillators[0]?.onended?.();
  assert.equal(ended, 1);
  assert.equal(gains[0]?.edges.length, 0);

  playNote(context, output, { kind: 'bass', beat: 0, length: 1, strength: 0.8, hz: 147 }, 4, 0.3);
  playNote(context, output, { kind: 'drum', beat: 0, length: 0.3, strength: 1 }, 4, 0.3);
  playNote(context, output, { kind: 'tick', beat: 0.5, length: 0.12, strength: 0.7 }, 4.15, 0.3);
  assert.equal(oscillators[1]?.type, 'square');
  assert.equal(noiseSources.length, 2);
  assert.equal(buffers.length, 1);
  assert.equal(noiseSources[0]?.buffer, noiseSources[1]?.buffer);
  assert.equal(noiseSources[0]?.edges[0], filters[1]);
  assert.equal(noiseSources[1]?.edges[0], filters[2]);
  assert.equal(filters[1]?.type, 'lowpass');
  assert.equal(filters[2]?.type, 'bandpass');
});

test('music: notes due wraps over the loop end', () => {
  const loop = makeLoop('ladai', 71);
  const expected = [
    ...loop.events.filter(note => note.beat >= 63).map(note => ({ note, beat: note.beat })),
    ...loop.events.filter(note => note.beat < 1).map(note => ({ note, beat: note.beat + 64 })),
  ];
  assert.ok(expected.some(event => event.beat === 64));
  assert.deepEqual(notesDue(loop, 63, 65), expected);
  assert.deepEqual([...notesDue(loop, 63, 64), ...notesDue(loop, 64, 65)], expected);
  assert.deepEqual(notesDue(loop, -1, 1), notesDue(loop, 0, 1));
  assert.deepEqual(notesDue(loop, 64, 64), []);

  const once = makeLoop('jeet', 71);
  assert.equal(notesDue(once, 0, once.beats + 1).length, once.events.length);
  assert.deepEqual(notesDue(once, once.beats, once.beats + 1), []);
});

test('music: tick books each note once', () => {
  const fake = fakeAudio();
  fake.clock.now = 3;
  const state = musicNew(fake.context);
  state.loop = makeLoop('ladai', 71);
  const allStarts = () => [...fake.oscillators, ...fake.noiseSources].flatMap(source => source.starts).sort((a, b) => a - b);

  musicTick(state);
  musicTick(state);
  assert.deepEqual(allStarts(), [3, 3]);
  assert.equal(state.voices.size, 2);
  fake.oscillators[0]?.onended?.();
  assert.equal(state.voices.size, 1);

  fake.clock.now = 3.25;
  musicTick(state);
  musicTick(state);
  const third = 3 + 0.5 * (60 / TRACKS.ladai.bpm);
  assert.deepEqual(allStarts(), [3, 3, third]);

  fake.clock.now = 6.3;
  fake.clock.state = 'suspended';
  musicTick(state);
  assert.deepEqual(allStarts(), [3, 3, third]);
  fake.clock.state = 'running';
  musicTick(state);
  assert.ok(allStarts().length > 3);
  assert.ok(allStarts().slice(3).every(at => at >= 6.3 && at < 6.5));
});

test('music: same track does not restart', () => {
  const fake = fakeAudio();
  const state = musicNew(fake.context);
  const ticks: (() => void)[] = [];
  let cancellations = 0;
  const every = (tick: () => void, ms: number) => {
    assert.equal(ms, 50);
    ticks.push(tick);
    return () => { cancellations++; };
  };

  setTrack(state, 'ladai', 71);
  const first = state.loop;
  const startedAt = state.startedAt;
  startMusic(state, every);
  startMusic(state, every);
  assert.equal(ticks.length, 1);
  assert.equal(state.voices.size, 2);

  fake.clock.now = 0.25;
  ticks[0]?.();
  assert.equal(state.voices.size, 3);
  assert.equal(fake.oscillators.length, 2);
  const nextBeat = state.nextBeat;
  setTrack(state, 'ladai', 99);
  assert.equal(state.loop, first);
  assert.equal(state.startedAt, startedAt);
  assert.equal(state.nextBeat, nextBeat);

  const held: number[] = [];
  Object.assign(fake.gains[1]!.gain, { cancelAndHoldAtTime: (time: number) => held.push(time) });
  setTrack(state, 'raat', 99);
  assert.equal(state.loop?.name, 'raat');
  assert.ok(state.startedAt > startedAt);
  assert.deepEqual(held, [0.25]);
  assert.deepEqual(fake.gains[1]?.gain.points.at(-1), { kind: 'linear', value: 0, time: 0.25 + 1.5 });
  assert.ok(fake.oscillators[1]!.stops.at(-1)! > 0.25);

  stopMusic(state);
  stopMusic(state);
  assert.equal(cancellations, 1);
  fake.clock.now = 3;
  ticks[0]?.();
  assert.equal(state.voices.size, 0);
  assert.equal(fake.oscillators.length, 3);
});

test('music: duck to 40 percent and back', () => {
  const fake = fakeAudio();
  const state = musicNew(fake.context);
  const master = fake.gains[0]!;
  const held: number[] = [];
  Object.assign(master.gain, { cancelAndHoldAtTime: (time: number) => held.push(time) });
  assert.equal(master.edges[0], fake.destination);
  assert.equal(master.gain.value, 1);
  setTrack(state, 'jeet', 71);
  startMusic(state, () => () => {});
  const voice = fake.gains[2]!;
  assert.equal(voice.edges[0], state.channel);
  assert.equal(fake.gains[1]!.edges[0], master);
  const notes = voice.gain.points.slice();

  fake.clock.now = 2;
  setDuck(state, true);
  setDuck(state, true);
  assert.deepEqual(master.gain.points, [{ kind: 'linear', value: 0.4, time: 2.2 }]);
  fake.clock.now = 2.4;
  setDuck(state, false);
  assert.deepEqual(held, [2, 2.4]);
  assert.deepEqual(master.gain.points.at(-1), { kind: 'linear', value: 1, time: 2.6 });
  assert.deepEqual(voice.gain.points, notes);
});

test('music: switch off books no notes', () => {
  const main = readFileSync('src/web/main.ts', 'utf8');
  assert.match(main, /!preferences.music[\s\S]*?setMusicOn\(music, false\);/);
  assert.match(main, /setMusicOn\(music, preferences.music\)/);
  assert.match(main, /if \(!music.enabled\) setMusicOn\(music, true\)/);
  const fake = fakeAudio();
  const state = musicNew(fake.context);
  const master = fake.gains[0]!;
  Object.assign(master.gain, { cancelAndHoldAtTime: () => {} });
  setMusicOn(state, false);
  setTrack(state, 'jeet', 71);
  startMusic(state, () => () => {});
  setDuck(state, true);
  fake.clock.now = 4;
  musicTick(state);
  assert.equal(fake.oscillators.length, 0);
  assert.deepEqual(master.gain.points, [{ kind: 'linear', value: 0, time: 0.2 }]);

  const loop = state.loop;
  const startedAt = state.startedAt;
  setMusicOn(state, true);
  assert.equal(state.loop, loop);
  assert.equal(state.startedAt, startedAt);
  assert.deepEqual(master.gain.points.at(-1), { kind: 'linear', value: 0.4, time: 4.2 });
  assert.deepEqual(fake.oscillators.map(source => source.starts[0]), [4, 4, 4, 4]);
  musicTick(state);
  assert.equal(fake.oscillators.length, 4);

  fake.clock.now = 4.3;
  setMusicOn(state, false);
  setMusicOn(state, false);
  assert.equal(state.voices.size, 0);
  assert.ok(fake.oscillators.every(source => source.stops.at(-1) === 4.5));
  fake.clock.now = 8;
  musicTick(state);
  assert.equal(fake.oscillators.length, 4);
});

test('music: melodies come only from table notes and the seed', () => {
  const text = readFileSync(new URL('../../src/audio/music.ts', import.meta.url), 'utf8');
  assert.match(text, /No existing song was copied/);
  const numericLists = /\[\s*(\d+(?:\.\d+)?(?:\s*,\s*\d+(?:\.\d+)?)+)\s*,?\s*\]/g;
  for (const [, numbers] of text.matchAll(numericLists)) {
    assert.ok(numbers?.split(',').some(value => Number(value) < 20), 'Pitch lists belong in design/music.json');
  }

  for (const name of Object.keys(TRACKS) as TrackName[]) {
    const pitches = new Set(TRACKS[name].notes);
    const line = (seed: number) => makeLoop(name, seed).events.flatMap(note => {
      if (!('hz' in note)) return [];
      const hz = note.kind === 'high' ? note.hz / 2 : note.kind === 'hold' && name !== 'jeet' ? note.hz * 2 : note.hz;
      assert.ok(pitches.has(hz), `${name} ${note.kind} uses a pitch outside the recipe`);
      return ['flute', 'pluck'].includes(note.kind) ? [[note.beat, hz]] : [];
    });
    const first = line(71);
    assert.deepEqual(line(71), first);
    const second = line(902);
    if (first.length > 0) assert.notDeepEqual(second, first);
  }
});

test('music: cross-fade takes 1.5 seconds', () => {
  const fake = fakeAudio();
  const state = musicNew(fake.context);
  setTrack(state, 'ladai', 11);
  startMusic(state, () => () => {});
  const first = state.channel;
  const early = state.nextBeat;
  fake.clock.now = .25;
  setTrack(state, 'raat', 12);
  assert.equal(state.outgoing?.channel, first);
  const incoming = state.channel;
  assert.notEqual(first, incoming);
  const a = fake.gains.find(g => g === (first as unknown))!;
  const b = fake.gains.find(g => g === (incoming as unknown))!;
  assert.deepEqual(a.gain.points.at(-1), { kind: 'linear', value: 0, time: 1.75 });
  assert.equal(b.gain.value, 0);
  assert.deepEqual(b.gain.points.at(-1), { kind: 'linear', value: 1, time: 1.75 });
  fake.clock.now = 1;
  musicTick(state);
  assert.ok(state.outgoing!.nextBeat > early);
  assert.ok(state.nextBeat > 0);
  assert.equal(a.edges.length, 1);
  fake.clock.now = 1.75;
  musicTick(state);
  assert.equal(state.outgoing, null);
  assert.equal(a.edges.length, 0);
  assert.equal(b.edges[0], state.master);
  setTrack(state, 'chowki', 13);
  fake.clock.now = 1.99;
  setTrack(state, 'raat', 14);
  assert.equal(state.channel, incoming, 'return to an existing loop without booking a third one');
  assert.equal(state.startedAt, .27);
  const oldName = () => state.outgoing?.loop?.name;
  assert.equal(oldName(), 'chowki');
  setTrack(state, 'sarhad', 101);
  setTrack(state, 'commander', 77);
  assert.equal(state.pending?.name, 'commander');
  fake.clock.now = 2.05;
  musicTick(state);
  assert.equal(state.loop?.name, 'commander');
  assert.equal(oldName(), 'raat');
  stopMusic(state);
  assert.equal(state.outgoing, null);
});
