import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { play, unlockAudio } from '../../src/web/audio.ts';

test('audio unlock: once', async () => {
  let made = 0, resumed = 0, played = 0;
  let state: AudioContextState = 'suspended';
  let ready = () => {};
  const resume = new Promise<void>((resolve) => {
    ready = () => { state = 'running'; resolve(); };
  });
  const parameter = { value: 0, setValueAtTime() {}, exponentialRampToValueAtTime() {} };
  const node = { connect() {}, disconnect() {} };
  const context = {
    get state() { return state; },
    currentTime: 0,
    destination: {},
    resume() { resumed++; return resume; },
    createDynamicsCompressor() {
      return { ...node, threshold: { value: 0 }, knee: { value: 0 }, ratio: { value: 0 }, attack: { value: 0 }, release: { value: 0 } };
    },
    createGain() { return { ...node, gain: { ...parameter } }; },
    createOscillator() {
      return { ...node, frequency: { ...parameter }, start() { played++; }, stop() {} };
    },
  } as unknown as AudioContext;
  const make = () => { made++; return context; };

  unlockAudio(make);
  unlockAudio(make);
  play('pickup');
  assert.equal(made, 1);
  assert.equal(resumed, 1);
  assert.equal(played, 0);

  ready();
  await resume;
  unlockAudio(make);
  assert.equal(made, 1);
  assert.equal(resumed, 1);
  assert.equal(played, 1);
  play('locked');
  assert.equal(played, 2);
});

test('audio unlock: handlers call it', () => {
  const source = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(source, /\bwatchPointers\(\s*canvas,[\s\S]*?\bevent\s*=>\s*\{\s*if\s*\(event\.kind === 'down'\)\s*void unlock\(liveSfx\);/);
  assert.match(source, /\baddEventListener\('keydown',\s*\(e\)\s*=>\s*\{\s*void unlock\(liveSfx\);/);
});
