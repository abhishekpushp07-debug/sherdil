// Every sound is made here with WebAudio: tones and filtered noise. There are no sound files.
import type { GameEvent } from '../core/types.ts';

type Recipe = { wave: OscillatorType | 'noise'; from: number; to: number; secs: number; gain: number };
export const SFX: Record<string, Recipe> = {
  fire: { wave: 'square', from: 520, to: 140, secs: 0.06, gain: 0.05 },
  boom: { wave: 'noise', from: 900, to: 60, secs: 0.45, gain: 0.35 },
  kill: { wave: 'triangle', from: 220, to: 90, secs: 0.09, gain: 0.07 },
  hurt: { wave: 'sawtooth', from: 180, to: 70, secs: 0.2, gain: 0.2 },
  pickup: { wave: 'sine', from: 660, to: 990, secs: 0.12, gain: 0.12 },
  levelup: { wave: 'triangle', from: 440, to: 1320, secs: 0.4, gain: 0.18 },
  rail: { wave: 'sawtooth', from: 1400, to: 200, secs: 0.16, gain: 0.12 },
  flare: { wave: 'sine', from: 300, to: 1200, secs: 0.7, gain: 0.1 },
  end: { wave: 'triangle', from: 330, to: 660, secs: 0.9, gain: 0.2 },
};

let ac: AudioContext | null = null;
let last = 0;
export let soundOn = true;
export const setSound = (on: boolean): void => { soundOn = on; };

export function play(name: string): void {
  const r = SFX[name];
  if (!r || !soundOn) return;
  try {
    ac ??= new AudioContext();
    const t = ac.currentTime;
    const g = ac.createGain();
    g.gain.setValueAtTime(r.gain, t);
    g.gain.exponentialRampToValueAtTime(0.0001, t + r.secs);
    g.connect(ac.destination);
    if (r.wave === 'noise') {
      const buf = ac.createBuffer(1, Math.ceil(ac.sampleRate * r.secs), ac.sampleRate);
      const d = buf.getChannelData(0);
      for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1; // screen-side only: the rules never use Math.random
      const src = ac.createBufferSource();
      src.buffer = buf;
      const f = ac.createBiquadFilter();
      f.type = 'lowpass';
      f.frequency.setValueAtTime(r.from, t);
      f.frequency.exponentialRampToValueAtTime(r.to, t + r.secs);
      src.connect(f); f.connect(g); src.start(t);
    } else {
      const o = ac.createOscillator();
      o.type = r.wave;
      o.frequency.setValueAtTime(r.from, t);
      o.frequency.exponentialRampToValueAtTime(r.to, t + r.secs);
      o.connect(g); o.start(t); o.stop(t + r.secs);
    }
  } catch { /* no audio on this device: the game stays silent */ }
}

/** Turn one tick of game events into sounds. Gunfire is limited to one sound every 70 ms. */
export function playEvents(events: readonly GameEvent[], nowMs: number): void {
  for (const e of events) {
    if (e.type === 'fire' && e.weapon !== 'bayonet') { if (nowMs - last > 70) { last = nowMs; play('fire'); } }
    else if (e.type === 'boom') play('boom');
    else if (e.type === 'kill') { if (nowMs - last > 40) play('kill'); }
    else if (e.type === 'hurt') play('hurt');
    else if (e.type === 'pickup') play('pickup');
    else if (e.type === 'levelup') play('levelup');
    else if (e.type === 'rail') play('rail');
    else if (e.type === 'flare') play('flare');
    else if (e.type === 'end') play('end');
  }
}
