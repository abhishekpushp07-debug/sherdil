import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { weatherCues } from '../../src/audio/weather-cues.ts';
import { addBlast, updateBlasts } from '../../src/core/combat.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { World } from '../../src/core/types.ts';
import { playEvents, playWeather } from '../../src/web/audio.ts';

const fresh = (id: number) => createWorld(missionById(id), 7, expectedLoadout(id));

test('cues: flare and new red circle', () => {
  const w = fresh(5);
  w.tick = 31;
  w.events = [{ type: 'flare' }];
  addBlast(w, 'them', w.p.pos, 64, 16, 0.8, 'drone');
  updateBlasts(w);
  addBlast(w, 'us', w.p.pos, 64, 16, 1.5, 'grenade');
  addBlast(w, 'them', w.p.pos, 64, 16, 1.5, 'shell');

  const first = weatherCues(w);
  assert.deepEqual(first.cues, ['flare', 'warn', 'warn']);
  assert.deepEqual(weatherCues(w, first.state).cues, []);

  w.tick++;
  w.events = [];
  updateBlasts(w);
  const later = weatherCues(w, first.state);
  assert.deepEqual(later.cues, []);

  w.tick++;
  w.blasts = [];
  const expired = weatherCues(w, later.state);
  assert.deepEqual(expired.state.heard, []);
  addBlast(w, 'them', w.p.pos, 64, 16, 1.5, 'shell');
  w.tick++;
  assert.deepEqual(weatherCues(w, expired.state).cues, ['warn']);
});

function addBoulder(w: World): void {
  w.shots.push({
    side: 'rock', pos: { ...w.p.pos }, vel: { x: 0, y: 200 }, damage: 22, pierce: 0, life: 9, r: 24, hit: [],
  });
}

test('cues: new boulder and storm wind', () => {
  const w = fresh(8);
  assert.deepEqual(weatherCues(w).cues, []);
  w.tick = 60;
  addBoulder(w);
  const first = weatherCues(w);
  assert.deepEqual(first.cues, ['boulder', 'wind']);
  assert.deepEqual(weatherCues(w, first.state).cues, []);

  w.tick = 61;
  w.shots[0]!.life -= 1 / 30;
  const next = weatherCues(w, first.state);
  assert.deepEqual(next.cues, []);
  w.tick = 120;
  assert.deepEqual(weatherCues(w, next.state).cues, ['wind']);

  const rockfall = fresh(9);
  rockfall.tick = 60;
  addBoulder(rockfall);
  assert.deepEqual(weatherCues(rockfall).cues, ['boulder']);
});

test('cues: played once in game', t => {
  const starts: string[] = [];
  const sweeps: [number, number][] = [];
  const node = { connect() {}, disconnect() {}, stop() {} };
  const param = { setValueAtTime() {}, exponentialRampToValueAtTime() {} };
  const context = {
    state: 'running', currentTime: 0, destination: {},
    createDynamicsCompressor: () => ({ ...node, threshold: {}, knee: {}, ratio: {}, attack: {}, release: {} }),
    createGain: () => ({ ...node, gain: { ...param } }),
    createOscillator: () => ({ ...node, frequency: { ...param }, start() { starts.push('tone'); } }),
    createBuffer: (_channels: number, size: number, rate: number) => ({
      duration: size / rate, getChannelData: () => new Float32Array(size),
    }),
    createBufferSource: () => ({ ...node, playbackRate: {}, start() { starts.push('buffer'); } }),
    createBiquadFilter() {
      let start = 0;
      return { ...node, frequency: {
        setValueAtTime(value: number) { start = value; },
        exponentialRampToValueAtTime(end: number) { sweeps.push([start, end]); },
      } };
    },
  };
  const original = Object.getOwnPropertyDescriptor(globalThis, 'AudioContext');
  Object.defineProperty(globalThis, 'AudioContext', { configurable: true, value: function () { return context; } });
  t.after(() => {
    if (original) Object.defineProperty(globalThis, 'AudioContext', original);
    else Reflect.deleteProperty(globalThis, 'AudioContext');
  });

  const w = fresh(18);
  w.tick = 60;
  w.events = [{ type: 'flare' }];
  addBlast(w, 'them', w.p.pos, 64, 16, 0.8, 'drone');
  addBoulder(w);
  playEvents(w.events, 0);
  assert.deepEqual(starts, []);

  const state = playWeather(w);
  assert.deepEqual(starts, ['buffer', 'tone', 'buffer', 'buffer']);
  assert.deepEqual(sweeps, [[200, 60], [500, 300]]);
  playWeather(w, state);
  assert.equal(starts.length, 4);

  w.tick++;
  w.shots.length = 0;
  w.events = [{ type: 'flare' }, { type: 'pickup', kind: 'roshni' }];
  playWeather(w, state);
  playEvents(w.events, 1000);
  assert.deepEqual(starts.slice(4), ['buffer'], 'one flare voice when a pickup and a script coincide');

  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /\bstep\(world, input\);[\s\S]*?watch\(soundMemory, world\)[\s\S]*?playCue\(liveSfx, cue.name, now, cue.pos, world.p.pos\)/);
});

test('cues: real scripts reach the observer once after a complete tick', () => {
  for (const [mission, end, expected] of [
    [5, 966, ['flare']], [7, 110, ['warn', 'warn']], [8, 65, ['wind']], [9, 65, ['boulder']],
  ] as const) {
    const w = createWorld({ ...missionById(mission), waves: [], placed: [] }, 1999, expectedLoadout(mission));
    const heard: string[] = [];
    let previous: ReturnType<typeof weatherCues>['state'] | undefined;
    for (let tick = 1; tick <= end; tick++) {
      step(w, { mx: 0, my: 0, pick: -1 });
      assert.equal(w.tick, tick);
      const { cues, state } = weatherCues(w, previous);
      heard.push(...cues);
      previous = state;
    }
    assert.deepEqual(heard, expected, 'mission ' + mission);
  }
});
