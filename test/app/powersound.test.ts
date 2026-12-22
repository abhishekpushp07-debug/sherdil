import assert from 'node:assert/strict';
import { test } from 'node:test';
import recipes from '../../design/sfx.json' with { type: 'json' };
import { pickupSound } from '../../src/audio/sfx.ts';
import type { PickupKind } from '../../src/core/types.ts';
import { playEvents, setSound } from '../../src/web/audio.ts';

test('sound: pickup kinds', () => {
  const expected = {
    gussa: 'gussa', tiranga: 'tiranga', hawai: 'plane', roshni: 'flare',
    dawai: 'pickup', goli: 'pickup', josh: 'josh',
  } satisfies Record<PickupKind, string>;
  for (const kind of Object.keys(expected) as PickupKind[]) {
    const name = pickupSound(kind);
    assert.equal(name, expected[kind]);
    assert.ok(recipes.some(row => row.name === name), name);
  }
});

test('sound: pickup plays its own', t => {
  const frequencies: number[] = [], peaks: number[] = [];
  let tones = 0, buffers = 0;
  const node = { connect() {}, disconnect() {}, stop() {} };
  const context = {
    state: 'running', currentTime: 0, sampleRate: 48_000, destination: {},
    createDynamicsCompressor: () => ({ ...node, threshold: {}, knee: {}, ratio: {}, attack: {}, release: {} }),
    createGain: () => ({ ...node, gain: {
      setValueAtTime() {}, setTargetAtTime() {}, cancelScheduledValues() {},
      exponentialRampToValueAtTime(value: number) { if (value > 0.0001) peaks.push(value); },
    } }),
    createOscillator: () => ({
      ...node, start() { tones++; }, frequency: {
        setValueAtTime(value: number) { frequencies.push(value); },
        exponentialRampToValueAtTime() {},
      },
    }),
    createBuffer: (_channels: number, size: number, rate: number) => ({
      duration: size / rate, getChannelData: () => new Float32Array(size),
    }),
    createBufferSource: () => ({ ...node, playbackRate: {}, start() { buffers++; } }),
  };
  const old = Object.getOwnPropertyDescriptor(globalThis, 'AudioContext');
  Object.defineProperty(globalThis, 'AudioContext', { configurable: true, value: function () { return context; } });
  t.after(() => {
    if (old) Object.defineProperty(globalThis, 'AudioContext', old);
    else Reflect.deleteProperty(globalThis, 'AudioContext');
  });

  const pickup = (kind: PickupKind) => ({ type: 'pickup', kind } as const);
  const powers = [pickup('gussa'), pickup('tiranga'), pickup('hawai')];
  const rows = ['gussa', 'tiranga', 'plane'].map(name => recipes.find(row => row.name === name)!);
  setSound(false);
  playEvents(powers, 0);
  assert.equal(tones, 0);
  setSound(true);
  playEvents([...powers, ...powers], 0);
  assert.equal(tones, 3);
  assert.deepEqual(frequencies, rows.map(row => row.from));
  assert.deepEqual(peaks, rows.map(row => row.gain));

  playEvents([pickup('dawai'), pickup('goli'), pickup('josh'), pickup('roshni'), { type: 'flare' }], 0);
  assert.equal(tones, 5, 'medicine and ammo share one pickup tone');
  assert.deepEqual(peaks.slice(3), [0.12, 0.03]);
  assert.equal(buffers, 1, 'roshni shares the field flare sound');
  playEvents(powers, 999);
  assert.equal(tones, 5);
  playEvents(powers, 1000);
  assert.equal(tones, 8);
});
