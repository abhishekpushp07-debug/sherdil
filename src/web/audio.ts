// WebAudio is optional. The game does not depend on an audio device.
import type { GameEvent } from '../core/types.ts';
import { isFieldSound, makeFieldBuffer, type FieldSound } from './field-sound.ts';

type Tone = { wave: OscillatorType; from: number; to: number; secs: number; gain: number };
const TONES: Readonly<Record<string, Tone>> = {
  pickup: { wave: 'sine', from: 660, to: 990, secs: 0.12, gain: 0.12 },
  levelup: { wave: 'triangle', from: 440, to: 1320, secs: 0.4, gain: 0.18 },
  end: { wave: 'triangle', from: 330, to: 660, secs: 0.9, gain: 0.2 },
};

const SPACING: Record<FieldSound, number> = { fire: 70, boom: 115, kill: 90, hurt: 135, rail: 105, flare: 220 };
const VOLUME = 0.78;
const MAX_VOICES = 12;
const VARIATION = [0.968, 1.023, 0.992, 1.04, 1] as const;

type Mixer = {
  context: AudioContext;
  input: DynamicsCompressorNode;
  volume: GainNode;
  voices: Set<AudioScheduledSourceNode>;
  effects: Map<FieldSound, AudioBuffer>;
  sequence: number;
};

let mixer: Mixer | undefined;
let unavailable = false;
let soundOn = true;
let activation = 0;
const lastPlayed = new Map<FieldSound, number>();

function getMixer(): Mixer | undefined {
  if (mixer || unavailable) return mixer;
  try {
    const context = new AudioContext();
    const input = context.createDynamicsCompressor();
    input.threshold.value = -14;
    input.knee.value = 12;
    input.ratio.value = 14;
    input.attack.value = 0.002;
    input.release.value = 0.14;
    const volume = context.createGain();
    volume.gain.value = VOLUME;
    input.connect(volume);
    volume.connect(context.destination);
    mixer = { context, input, volume, voices: new Set(), effects: new Map(), sequence: 0 };
  } catch {
    unavailable = true;
  }
  return mixer;
}

export function setSound(on: boolean): void {
  if (soundOn === on) return;
  soundOn = on;
  activation++;
  if (!mixer || mixer.context.state === 'closed') return;
  const start = mixer.context.currentTime;
  mixer.volume.gain.cancelScheduledValues(start);
  mixer.volume.gain.setTargetAtTime(on ? VOLUME : 0, start, 0.008);
  if (!on) for (const voice of mixer.voices) voice.stop(start + 0.042);
}

function schedule(current: Mixer, sound: FieldSound | Tone): boolean {
  if (current.voices.size >= MAX_VOICES) return false;
  const { context, input, voices, effects } = current;
  const start = context.currentTime;
  let source: AudioScheduledSourceNode;
  let envelope: GainNode | undefined;
  let duration: number;

  if (typeof sound === 'string') {
    let buffer = effects.get(sound);
    if (!buffer) {
      buffer = makeFieldBuffer(context, sound);
      effects.set(sound, buffer);
    }
    const player = context.createBufferSource();
    const rate = VARIATION[current.sequence++ % VARIATION.length] ?? 1;
    player.buffer = buffer;
    player.playbackRate.value = rate;
    duration = buffer.duration / rate;
    source = player;
  } else {
    const oscillator = context.createOscillator();
    oscillator.type = sound.wave;
    oscillator.frequency.setValueAtTime(sound.from, start);
    oscillator.frequency.exponentialRampToValueAtTime(sound.to, start + sound.secs);
    envelope = context.createGain();
    envelope.gain.setValueAtTime(0.0001, start);
    envelope.gain.exponentialRampToValueAtTime(sound.gain, start + 0.004);
    envelope.gain.exponentialRampToValueAtTime(0.0001, start + sound.secs);
    envelope.connect(input);
    duration = sound.secs;
    source = oscillator;
  }

  source.connect(envelope ?? input);
  source.onended = () => {
    voices.delete(source);
    source.disconnect();
    envelope?.disconnect();
  };
  source.start(start);
  source.stop(start + duration);
  voices.add(source);
  return true;
}

function emit(sound: FieldSound | Tone, interactive = false): boolean {
  if (!soundOn) return false;
  try {
    const current = getMixer();
    if (!current) return false;
    const { context } = current;
    if (context.state === 'running') return schedule(current, sound);
    if (interactive && context.state === 'suspended') {
      const request = ++activation;
      const time = performance.now();
      void context.resume().then(() => {
        if (soundOn && activation === request && performance.now() - time < 180) schedule(current, sound);
      }).catch(() => { /* Audio stays silent without browser permission. */ });
    }
  } catch { /* The game stays silent if WebAudio is unavailable. */ }
  return false;
}

export function play(name: string): void {
  const sound = isFieldSound(name) ? name : Object.hasOwn(TONES, name) ? TONES[name] : undefined;
  if (sound) emit(sound, true);
}

/** Limit repeated nearby impacts and let the sniper's rail event carry its own report. */
export function playEvents(events: readonly GameEvent[], nowMs: number): void {
  if (!soundOn) return;
  for (const event of events) {
    const kind = event.type;
    if (isFieldSound(kind)) {
      if (event.type === 'fire' && (event.weapon === 'bayonet' || event.weapon === 'sniper')) continue;
      if (kind === 'kill' && nowMs - (lastPlayed.get('fire') ?? -Infinity) < 40) continue;
      if (nowMs - (lastPlayed.get(kind) ?? -Infinity) >= SPACING[kind] && emit(kind)) lastPlayed.set(kind, nowMs);
    } else if (kind === 'pickup' || kind === 'levelup' || kind === 'end') {
      const tone = TONES[kind];
      if (tone) emit(tone);
    }
  }
}
