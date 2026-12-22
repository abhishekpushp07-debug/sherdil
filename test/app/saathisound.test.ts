import assert from 'node:assert/strict';
import { test } from 'node:test';
import recipes from '../../design/sfx.json' with { type: 'json' };
import { saathiSound } from '../../src/audio/sfx.ts';
import { SAATHI_ORDER } from '../../src/core/data/arsenal.ts';
import { play, playEvents, setSound } from '../../src/web/audio.ts';

test('sound: saathi mapping', () => {
  assert.deepEqual(SAATHI_ORDER.map(saathiSound), ['fire', null, 'fire_lmg', 'fire']);
  for (const kind of SAATHI_ORDER) {
    const sound = saathiSound(kind);
    if (sound !== null) assert.ok(recipes.some(recipe => recipe.name === sound), kind);
  }
});

test('sound: saathi volley is soft', t => {
  const peaks: number[] = [];
  const starts: string[] = [];
  const node = { connect() {}, disconnect() {}, stop() {} };
  const context = {
    state: 'running', currentTime: 0, sampleRate: 48_000, destination: {},
    createDynamicsCompressor: () => ({ ...node, threshold: {}, knee: {}, ratio: {}, attack: {}, release: {} }),
    createGain: () => ({ ...node, gain: {
      setValueAtTime() {}, setTargetAtTime() {}, cancelScheduledValues() {},
      exponentialRampToValueAtTime(value: number) { if (value > 0.0001) peaks.push(value); },
    } }),
    createOscillator: () => ({
      ...node, frequency: { setValueAtTime() {}, exponentialRampToValueAtTime() {} },
      start() { starts.push('tone'); },
    }),
    createBuffer: (_channels: number, size: number, rate: number) => ({
      duration: size / rate, getChannelData: () => new Float32Array(size),
    }),
    createBufferSource: () => ({ ...node, playbackRate: {}, start() { starts.push('buffer'); } }),
  };
  const old = Object.getOwnPropertyDescriptor(globalThis, 'AudioContext');
  Object.defineProperty(globalThis, 'AudioContext', { configurable: true, value: function () { return context; } });
  t.after(() => {
    if (old) Object.defineProperty(globalThis, 'AudioContext', old);
    else Reflect.deleteProperty(globalThis, 'AudioContext');
  });

  const rifle = { type: 'saathi', kind: 'rifle' } as const;
  const medic = { type: 'saathi', kind: 'medic' } as const;
  const gunner = { type: 'saathi', kind: 'gunner' } as const;
  playEvents([rifle], 0);
  assert.deepEqual(peaks, [0.03]);
  playEvents([medic, gunner, gunner, { type: 'fire', weapon: 'insas' }], 0);
  assert.deepEqual(peaks, [0.03, 0.036]);
  assert.deepEqual(starts, ['tone', 'tone', 'buffer'], 'player fire keeps its own report');
  playEvents([medic], 71);
  playEvents([medic], 72);
  playEvents([gunner], 249);
  assert.deepEqual(peaks, [0.03, 0.036, 0.03]);
  playEvents([gunner], 250);
  assert.deepEqual(peaks, [0.03, 0.036, 0.03, 0.036]);

  const p = { x: 0, y: 0 };
  playEvents([{ type: 'rail', a: p, b: p, side: 'us' }, { type: 'saathi', kind: 'marksman' }], 300);
  assert.deepEqual(starts.slice(5), ['buffer'], 'marksman rail sounds exactly once');
  setSound(false);
  playEvents([gunner, rifle], 600);
  assert.equal(starts.length, 6);
  setSound(true);
  playEvents([rifle], 600);
  play('tap', 0.5);
  play('tap');
  assert.deepEqual(peaks.slice(4), [0.03, 0.04, 0.08], 'mute and volume leave recipe gains intact');
});
