// Measures scheduler work with the fake audio fixture and a simulated clock.
import { performance } from 'node:perf_hooks';
import { makeLoop, musicNew, musicTick, setTrack, TRACKS, type TrackName } from '../src/audio/music.ts';
import { fakeAudio } from '../test/app/fake-music.ts';

const titles = Object.keys(TRACKS) as TrackName[];
const seed = 1999;
const tickSeconds = 0.05;
const tickCount = 60 / tickSeconds;
const budgetMs = 4;

function scheduleMinute() {
  const audio = fakeAudio();
  const state = musicNew(audio.context);
  const active = new Set<(typeof audio.oscillators)[number] | (typeof audio.noiseSources)[number]>();
  let oscillatorCount = 0, noiseCount = 0;
  let totalMs = 0, worstMs = 0, mostNotes = 0;

  for (let tick = 0; tick < tickCount; tick++) {
    audio.clock.now = tick * tickSeconds;
    for (const source of active) {
      if ((source.stops.at(-1) ?? Infinity) > audio.clock.now) continue;
      source.onended?.();
      active.delete(source);
    }

    const ticksPerTrack = tickCount / titles.length;
    if (tick % ticksPerTrack === 0) {
      const name = titles[tick / ticksPerTrack]!;
      setTrack(state, name, seed, name === 'commander');
    }

    const start = performance.now();
    musicTick(state);
    const elapsed = performance.now() - start;
    totalMs += elapsed;
    worstMs = Math.max(worstMs, elapsed);

    const notes = audio.oscillators.length - oscillatorCount + audio.noiseSources.length - noiseCount;
    mostNotes = Math.max(mostNotes, notes);
    for (const source of audio.oscillators.slice(oscillatorCount)) active.add(source);
    for (const source of audio.noiseSources.slice(noiseCount)) active.add(source);
    oscillatorCount = audio.oscillators.length;
    noiseCount = audio.noiseSources.length;
  }
  return { meanMs: totalMs / tickCount, worstMs, mostNotes };
}

scheduleMinute(); // Warm the scheduler, note shapes and fake context before measuring.
for (const name of titles) {
  const start = performance.now();
  const loop = makeLoop(name, seed, name === 'commander');
  const elapsed = performance.now() - start;
  console.log(`${name}${name === 'commander' ? ' (fast)' : ''}: ${elapsed.toFixed(3)} ms (${loop.events.length} notes)`);
}

const { meanMs, worstMs, mostNotes } = scheduleMinute();
console.log(`${tickCount} fake-clock ticks: mean ${meanMs.toFixed(3)} ms, worst ${worstMs.toFixed(3)} ms`);
console.log(`Most notes booked in one tick: ${mostNotes}`);
if (worstMs > budgetMs) process.exitCode = 1;
