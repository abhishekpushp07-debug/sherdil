// WebAudio is optional. The game does not depend on an audio device.
import { pickupSound, saathiSound, RECIPES, sfxNew, play as playCue } from '../audio/sfx.ts';
import { weatherCues, type WeatherCueState } from '../audio/weather-cues.ts';
import type { GameEvent, World } from '../core/types.ts';
import type { FootSurface } from '../render/valley/tracks.ts';
import { isFieldSound, makeFieldBuffer, type FieldSound } from './field-sound.ts';

type Tone = { wave: OscillatorType | 'noise'; from: number; to: number; secs: number; gain: number };
export const SFX: Readonly<Record<string, Tone>> = {
  fire: { wave: 'square', from: 520, to: 140, secs: 0.06, gain: 0.05 },
  fire_lmg: { wave: 'square', from: 380, to: 110, secs: 0.09, gain: 0.06 },
  medal: { wave: 'triangle', from: 659, to: 1319, secs: 0.6, gain: 0.2 },
  star: { wave: 'triangle', from: 660, to: 1320, secs: 0.25, gain: 0.18 },
  gussa: { wave: 'sawtooth', from: 110, to: 440, secs: 0.5, gain: 0.2 },
  tiranga: { wave: 'sine', from: 523, to: 1047, secs: 0.9, gain: 0.2 },
  plane: { wave: 'sawtooth', from: 90, to: 240, secs: 1, gain: 0.15 },
  josh: { wave: 'sine', from: 880, to: 1100, secs: 0.04, gain: 0.03 },
  pickup: { wave: 'sine', from: 660, to: 990, secs: 0.12, gain: 0.12 },
  locked: { wave: 'square', from: 160, to: 120, secs: 0.12, gain: 0.08 },
  tap: { wave: 'sine', from: 500, to: 700, secs: 0.05, gain: 0.08 },
  low: { wave: 'sine', from: 90, to: 80, secs: 0.25, gain: 0.15 },
  levelup: { wave: 'triangle', from: 440, to: 1320, secs: 0.4, gain: 0.18 },
  card: { wave: 'triangle', from: 660, to: 880, secs: 0.1, gain: 0.12 },
  warn: { wave: 'square', from: 880, to: 880, secs: 0.08, gain: 0.06 },
  boulder: { wave: 'noise', from: 200, to: 60, secs: 0.6, gain: 0.12 },
  wind: { wave: 'noise', from: 500, to: 300, secs: 2, gain: 0.05 },
  end: { wave: 'triangle', from: 330, to: 660, secs: 0.9, gain: 0.2 },
};

type StepSound = 'step-snow' | 'step-timber';
const SPACING: Record<Exclude<FieldSound, StepSound>, number> = { fire: 70, boom: 115, kill: 90, hurt: 135, rail: 105, flare: 220 };
// Keep the companion recipes' rate limits independent of the player's field sounds.
type SaathiSound = NonNullable<ReturnType<typeof saathiSound>>;
const SAATHI_SPACING: Record<SaathiSound, number> = { fire: 1000 / 14, fire_lmg: 1000 / 4 };
const VOLUME = 0.78;
const MAX_VOICES = 12;
const VARIATION = [0.968, 1.023, 0.992, 1.04, 1] as const;

const WIND = { calm: { level: 0.12, cutoff: 570 }, blizzard: { level: 0.28, cutoff: 1130 } };
type WindMode = keyof typeof WIND;
type WindVoice = { source: AudioBufferSourceNode; gain: GainNode; filter: BiquadFilterNode; mode: WindMode | null };

type Mixer = {
  context: AudioContext;
  input: DynamicsCompressorNode;
  volume: GainNode;
  voices: Map<AudioScheduledSourceNode, GainNode | undefined>;
  effects: Map<FieldSound, AudioBuffer>;
  sequence: number;
  wind: WindVoice | undefined;
  windBuffer: AudioBuffer | undefined;
  windUnavailable: boolean;
};

let mixer: Mixer | undefined;
let unavailable = false;
let soundOn = true;
let activation = 0;
let unlockAttempted = false;
let gestureResume: Promise<void> | undefined;
let windMode: WindMode | null = null;
const lastPickup = new Map<string, number>();
const lastSaathi = new Map<SaathiSound, number>();
const lastPlayed = new Map<FieldSound, number>();

function makeAudioContext(): AudioContext {
  return new AudioContext();
}

function getMixer(make = makeAudioContext): Mixer | undefined {
  if (mixer || unavailable) return mixer;
  try {
    const context = make();
    const input = context.createDynamicsCompressor();
    input.threshold.value = -14;
    input.knee.value = 12;
    input.ratio.value = 14;
    input.attack.value = 0.002;
    input.release.value = 0.14;
    const volume = context.createGain();
    volume.gain.value = soundOn ? VOLUME : 0;
    input.connect(volume);
    volume.connect(context.destination);
    mixer = {
      context, input, volume, voices: new Map(), effects: new Map(), sequence: 0,
      wind: undefined, windBuffer: undefined, windUnavailable: false,
    };
  } catch {
    unavailable = true;
  }
  return mixer;
}

export function unlockAudio(make = makeAudioContext): void {
  if (unlockAttempted) return;
  unlockAttempted = true;
  const current = getMixer(make);
  if (!current) return;
  try {
    gestureResume = current.context.resume();
    void gestureResume.catch(() => { /* Browser audio may be unavailable. */ });
    // Same-handler pickup sounds share this resume; later gestures can recover independently.
    queueMicrotask(() => { gestureResume = undefined; });
  } catch { /* The game stays silent if audio cannot resume. */ }
}

function makeWind(context: BaseAudioContext): AudioBuffer {
  const rate = 12_000;
  const samples = rate * 8;
  const blend = rate / 4;
  const buffer = context.createBuffer(1, samples, rate);
  const pcm = buffer.getChannelData(0);
  const gusts = [0.68, 0.59, 0.84, 0.67, 0.93, 0.72, 0.56, 0.76] as const;
  let seed = 7291;
  let floor = 0, body = 0, air = 0, hiss = 0;
  for (let i = 0; i < samples + blend; i++) {
    seed = (Math.imul(seed, 1664525) + 1013904223) | 0;
    const noise = seed / 2147483648;
    floor += (noise - floor) * 0.011;
    body += (noise - body) * 0.055;
    air += (noise - air) * 0.24;
    hiss += (noise - hiss) * 0.61;

    const phase = (i % samples) * gusts.length / samples;
    const index = Math.floor(phase);
    const t = phase - index;
    const a = gusts[index]!;
    const swell = a + (gusts[(index + 1) % gusts.length]! - a) * t * t * (3 - 2 * t);
    const sample = swell * (0.49 * (body - floor) + 0.62 * (air - body) + 0.17 * (hiss - air));
    if (i < samples) pcm[i] = sample;
    else {
      // Blend the continuation into the start, avoiding a tick at the loop seam.
      const at = i - samples;
      const mix = at / (blend - 1);
      pcm[at] = sample * (1 - mix) + pcm[at]! * mix;
    }
  }
  return buffer;
}

function releaseWind(current: Mixer, wind: WindVoice): void {
  wind.source.onended = null;
  wind.source.disconnect();
  wind.filter.disconnect();
  wind.gain.disconnect();
  if (current.wind === wind) current.wind = undefined;
}

function updateWind(current: Mixer): void {
  if (current.windUnavailable) return;
  const { context } = current;
  const running = context.state === 'running';
  const wanted = soundOn && running ? windMode : null;
  const existing = current.wind;
  if (!wanted) {
    if (!existing) return;
    if (!running) {
      if (context.state !== 'closed') existing.source.stop();
      releaseWind(current, existing);
    } else if (existing.mode !== null) {
      existing.mode = null;
      const now = context.currentTime;
      existing.gain.gain.cancelScheduledValues(now);
      existing.gain.gain.setTargetAtTime(0, now, 0.018);
      existing.source.stop(now + 0.105);
    }
    return;
  }

  if (existing) {
    // If the old loop is fading out, its ended handler starts the next one.
    if (existing.mode === null || existing.mode === wanted) return;
    existing.mode = wanted;
    existing.filter.frequency.setTargetAtTime(WIND[wanted].cutoff, context.currentTime, 0.14);
    existing.gain.gain.setTargetAtTime(WIND[wanted].level, context.currentTime, 0.10);
    return;
  }

  try {
    const source = context.createBufferSource();
    source.buffer = current.windBuffer ??= makeWind(context);
    source.loop = true;
    const filter = context.createBiquadFilter();
    filter.type = 'lowpass';
    filter.frequency.value = WIND[wanted].cutoff;
    filter.Q.value = 0.55;
    const gain = context.createGain();
    gain.gain.value = 0;
    source.connect(filter);
    filter.connect(gain);
    gain.connect(current.volume);
    const wind = { source, filter, gain, mode: wanted };
    current.wind = wind;
    source.onended = () => {
      releaseWind(current, wind);
      updateWind(current);
    };
    const now = context.currentTime;
    gain.gain.setTargetAtTime(WIND[wanted].level, now, 0.10);
    source.start(now);
  } catch {
    current.windUnavailable = true;
    if (current.wind) releaseWind(current, current.wind);
  }
}

export function setWind(mode: WindMode | null): void {
  windMode = mode;
  if (mixer) updateWind(mixer);
}

export function setSound(on: boolean): void {
  if (soundOn === on) return;
  soundOn = on;
  activation++;
  if (!mixer || mixer.context.state === 'closed') return;
  const start = mixer.context.currentTime;
  mixer.volume.gain.cancelScheduledValues(start);
  mixer.volume.gain.setTargetAtTime(on ? VOLUME : 0, start, 0.008);
  if (!on) for (const voice of mixer.voices.keys()) voice.stop(start + 0.042);
  updateWind(mixer);
}

function schedule(current: Mixer, sound: FieldSound | Tone, volume: number): boolean {
  // A volley can still be ringing when the world freezes and the player chooses.
  const choice = sound === RECIPES.levelup || sound === RECIPES.card
    || sound === SFX.levelup || sound === SFX.card || sound === RECIPES.warn || sound === RECIPES.leak;
  if (current.voices.size >= (choice ? MAX_VOICES : MAX_VOICES - 2)) return false;
  const { context, input, voices, effects } = current;
  const start = context.currentTime;
  const footstep = sound === 'step-snow' || sound === 'step-timber';
  let source: AudioScheduledSourceNode;
  let envelope: GainNode | undefined;
  let filter: BiquadFilterNode | undefined;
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
    if (footstep || volume !== 1) {
      envelope = context.createGain();
      envelope.gain.value = volume;
      envelope.connect(input);
    }
  } else {
    if (sound.wave === 'noise') {
      const player = context.createBufferSource();
      player.buffer = current.windBuffer ??= makeWind(context);
      filter = context.createBiquadFilter();
      filter.type = 'lowpass';
      filter.frequency.setValueAtTime(sound.from, start);
      filter.frequency.exponentialRampToValueAtTime(sound.to, start + sound.secs);
      source = player;
    } else {
      const oscillator = context.createOscillator();
      oscillator.type = sound.wave;
      oscillator.frequency.setValueAtTime(sound.from, start);
      oscillator.frequency.exponentialRampToValueAtTime(sound.to, start + sound.secs);
      source = oscillator;
    }
    envelope = context.createGain();
    envelope.gain.setValueAtTime(0.0001, start);
    envelope.gain.exponentialRampToValueAtTime(sound.gain * volume, start + 0.004);
    envelope.gain.exponentialRampToValueAtTime(0.0001, start + sound.secs);
    envelope.connect(input);
    duration = sound.secs;
  }

  if (filter) {
    source.connect(filter);
    filter.connect(envelope ?? input);
  } else source.connect(envelope ?? input);
  source.onended = () => {
    voices.delete(source);
    source.disconnect();
    envelope?.disconnect();
    filter?.disconnect();
  };
  source.start(start);
  source.stop(start + duration);
  voices.set(source, footstep ? envelope : undefined);
  return true;
}

function emit(sound: FieldSound | Tone, interactive = false, volume = 1): boolean {
  if (!soundOn || !(volume > 0 && volume <= 1)) return false;
  try {
    const current = getMixer();
    if (!current) return false;
    const { context } = current;
    if (context.state === 'running') return schedule(current, sound, volume);
    if (interactive && context.state === 'suspended') {
      const request = ++activation;
      const time = performance.now();
      const ready = gestureResume ?? context.resume();
      void ready.then(() => {
        if (soundOn && activation === request && performance.now() - time < 180) schedule(current, sound, volume);
      }).catch(() => { /* Audio stays silent without browser permission. */ });
    }
  } catch { /* The game stays silent if WebAudio is unavailable. */ }
  return false;
}

export { heartbeat } from '../audio/sfx.ts';

export function play(name: string, volume = 1): void {
  const sound = isFieldSound(name) ? name : Object.hasOwn(SFX, name) ? SFX[name] : undefined;
  if (sound) emit(sound, name !== 'low', volume);
}

export function playFootstep(surface: FootSurface): void {
  playCue(liveSfx, 'step_snow', performance.now(), undefined, undefined, surface === 'timber' ? 'timber' : undefined);
}

export function stopFootsteps(): void {
  if (!mixer || mixer.context.state === 'closed') return;
  const now = mixer.context.currentTime;
  for (const [node, footstepGain] of mixer.voices) {
    if (!footstepGain) continue;
    footstepGain.gain.cancelScheduledValues(now);
    footstepGain.gain.setTargetAtTime(0, now, 0.0035);
    node.stop(now + 0.018);
  }
}

/** Limit repeated nearby impacts and let the sniper's rail event carry its own report. */
export function playEvents(events: readonly GameEvent[], nowMs: number): void {
  if (!soundOn) return;
  for (const event of events) {
    // Scripted flares go through playWeather. Roshni keeps its pickup voice.
    if (event.type === 'flare') continue;
    const kind = event.type === 'pickup' ? pickupSound(event.kind) : event.type;
    if (isFieldSound(kind)) {
      if (event.type === 'fire' && (event.weapon === 'bayonet' || event.weapon === 'sniper')) continue;
      if (kind === 'kill' && nowMs - (lastPlayed.get('fire') ?? -Infinity) < 40) continue;
      if (nowMs - (lastPlayed.get(kind) ?? -Infinity) >= SPACING[kind] && emit(kind)) lastPlayed.set(kind, nowMs);
    } else if (event.type === 'saathi') {
      const name = saathiSound(event.kind);
      if (!name || nowMs - (lastSaathi.get(name) ?? -Infinity) < SAATHI_SPACING[name]) continue;
      if (emit(SFX[name]!, false, 0.6)) lastSaathi.set(name, nowMs);
    } else if (event.type === 'pickup') {
      const spacing = kind === 'pickup' ? 1000 / 6 : kind === 'josh' ? 1000 / 12 : 1000;
      if (nowMs - (lastPickup.get(kind) ?? -Infinity) >= spacing && emit(SFX[kind]!)) lastPickup.set(kind, nowMs);
    } else if (kind === 'levelup' || kind === 'end') {
      const tone = SFX[kind];
      if (tone) emit(tone);
    }
  }
}

export function playWeather(w: World, previous?: WeatherCueState): WeatherCueState {
  const { cues, state } = weatherCues(w, previous);
  for (const cue of cues) {
    // A simultaneous pickup already sounds the same flare via playEvents.
    if (cue === 'flare' && w.events.some(e => e.type === 'pickup' && e.kind === 'roshni')) continue;
    const sound = cue === 'flare' ? cue : SFX[cue];
    if (sound) emit(sound);
  }
  return state;
}

export function starTone(step: 0 | 1 | 2): Tone {
  const star = SFX.star!;
  const ratio = [1, 1.25, 1.5][step]!;
  return { ...star, from: star.from * ratio, to: star.to * ratio };
}

export function playStar(step: 0 | 1 | 2): void {
  emit(starTone(step));
}

// WebGL foot plants, weather and combat use a single gesture-unlocked context.
// Prefer the acoustic field buffers for existing effects and the recipe table
// for the remaining cues. Every voice still runs through the same mute bus.
export const liveSfx = sfxNew(() => getMixer()?.context ?? null, (name, volume, accent) => {
  if (!soundOn || !mixer) return false;
  if (name === 'step_snow') return schedule(mixer, accent === 'timber' ? 'step-timber' : 'step-snow', volume);
  if (name === 'star' && typeof accent === 'number') return schedule(mixer, starTone(accent), volume);
  return schedule(mixer, isFieldSound(name) ? name : RECIPES[name], volume);
});
