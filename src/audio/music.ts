import recipes from '../../design/music.json' with { type: 'json' };
import { rnd, rndInt, rngNew, type Rng } from '../core/rng.ts';

type Track = Readonly<Omit<typeof recipes[number], 'notes'> & { notes: readonly number[] }>;

function recipe(name: string): Track {
  const row = recipes.find(track => track.name === name);
  if (!row) throw new Error(`Missing music recipe for ${name}`);
  return row;
}

export const TRACKS = {
  chowki: recipe('chowki'), ladai: recipe('ladai'), raat: recipe('raat'),
  sarhad: recipe('sarhad'), commander: recipe('commander'), jeet: recipe('jeet'),
} as const;

export type TrackName = keyof typeof TRACKS;

type Beat = { readonly beat: number; readonly length: number; readonly strength: number };
type PitchedKind = 'hold' | 'flute' | 'bass' | 'pluck' | 'high';
type NoiseKind = 'drum' | 'tick';
export type NoteEvent = Beat & (
  | { [Kind in PitchedKind]: { readonly kind: Kind; readonly hz: number } }[PitchedKind]
  | { [Kind in NoiseKind]: { readonly kind: Kind } }[NoiseKind]
);

export type MusicLoop = Readonly<{ name: TrackName; beats: number; once: boolean; events: readonly NoteEvent[] }>;

const LOOP_BEATS = 64;

function chowki(notes: readonly number[], rng: Rng): NoteEvent[] {
  const events: NoteEvent[] = [{ kind: 'hold', beat: 0, length: LOOP_BEATS, hz: notes[2]! / 2, strength: 0.72 }];
  for (let phrase = 0; phrase < LOOP_BEATS; phrase += 16) {
    const leadIn = rndInt(rng, 3);
    const count = 6 + rndInt(rng, 4);
    let degree = 1 + rndInt(rng, notes.length - 2);
    for (let i = 0; i < count; i++) {
      if (i === count - 1) degree = 2;
      events.push({
        kind: 'flute', beat: phrase + leadIn + i, length: i === count - 1 ? 1.15 : 0.78,
        hz: notes[degree]!, strength: i % 3 === 0 ? 0.94 : 0.71,
      });
      const step = rndInt(rng, 3) - 1;
      degree = Math.max(0, Math.min(notes.length - 1, degree + step));
    }
  }
  return events;
}

function battleRhythm(notes: readonly number[]): NoteEvent[] {
  const events: NoteEvent[] = [];
  const bassWalk = [0, 0, 3, 1] as const;
  for (let beat = 0; beat < LOOP_BEATS; beat++) {
    const inBar = beat % 4;
    events.push({ kind: 'drum', beat, length: 0.29, strength: inBar === 0 ? 1 : inBar === 2 ? 0.83 : 0.59 });
    if (inBar === 0 || inBar === 2) {
      const degree = bassWalk[Math.floor(beat / 4) % bassWalk.length]!;
      events.push({ kind: 'bass', beat, length: inBar === 0 ? 1.15 : 0.87, hz: notes[degree]!, strength: inBar === 0 ? 1 : 0.78 });
    }
  }
  return events;
}

function battlePlucks(notes: readonly number[], rng: Rng, fast = false): NoteEvent[] {
  const first = rndInt(rng, notes.length);
  const second = (first + 1 + rndInt(rng, notes.length - 1)) % notes.length;
  const phrase = [
    { offset: 0.5, step: 0, strength: 0.91 },
    { offset: 1.75, step: 2, strength: 0.70 },
    { offset: 3, step: 1, strength: 0.82 },
  ];
  const events: NoteEvent[] = [];
  for (let bar = 0; bar < LOOP_BEATS; bar += 4) {
    const root = bar < 32 ? first : second;
    for (const { offset, step, strength } of phrase) {
      const degree = (root + step) % notes.length;
      events.push({ kind: 'pluck', beat: bar + offset, length: fast ? 0.3 : 0.54, hz: notes[degree]!, strength });
      if (fast) {
        events.push({
          kind: 'pluck', beat: bar + offset + 0.25, length: 0.29,
          hz: notes[(degree + 1) % notes.length]!, strength: strength * 0.56,
        });
      }
    }
  }
  return events;
}

function battle(notes: readonly number[], rng: Rng, withTicks: boolean): NoteEvent[] {
  const events = [...battleRhythm(notes), ...battlePlucks(notes, rng)];
  if (withTicks) {
    for (let beat = 0; beat < LOOP_BEATS; beat += 0.5) {
      events.push({ kind: 'tick', beat, length: 0.12, strength: beat % 1 === 0 ? 0.7 : 0.48 });
    }
  }
  return events;
}

function raat(notes: readonly number[], rng: Rng): NoteEvent[] {
  const events: NoteEvent[] = [];
  const pulse = [0, 0, 2, 1] as const;
  for (let beat = 0; beat < LOOP_BEATS; beat += 4) {
    events.push({ kind: 'hold', beat, length: 2.7, hz: notes[pulse[beat / 4 % pulse.length]!]! / 2, strength: 0.59 });
  }
  const high = [3, 2, 4, 1, 3, 2] as const;
  for (const [i, degree] of high.entries()) {
    events.push({ kind: 'high', beat: 2 + i * 10 + rndInt(rng, 3), length: 1.65, hz: notes[degree]! * 2, strength: 0.76 });
  }
  return events;
}

function commander(notes: readonly number[], rng: Rng, fast: boolean): NoteEvent[] {
  const events = battlePlucks(notes, rng, fast);
  const bass = [0, 0, 2, 0, 3, 0, 1, 1] as const;
  for (let beat = 0; beat < LOOP_BEATS; beat++) {
    events.push({ kind: 'drum', beat, length: 0.26, strength: beat % 4 === 0 ? 1 : 0.82 });
    events.push({ kind: 'drum', beat: beat + 0.5, length: 0.19, strength: 0.43 });
    events.push({ kind: 'bass', beat, length: 0.78, hz: notes[bass[beat % bass.length]!]!, strength: 0.87 });
  }
  return events;
}

export function makeLoop(name: TrackName, seed: number, fast = false): MusicLoop {
  const { notes } = TRACKS[name];
  if (name === 'jeet') {
    const beats = 8;
    return {
      name, beats, once: true,
      events: notes.map((hz, beat) => ({ kind: 'hold', beat, length: beats - beat, hz, strength: 0.74 + beat * 0.035 })),
    };
  }
  const rng = rngNew(seed);
  let events: NoteEvent[];
  switch (name) {
    case 'chowki': events = chowki(notes, rng); break;
    case 'ladai':
    case 'sarhad': events = battle(notes, rng, name === 'sarhad'); break;
    case 'raat': events = raat(notes, rng); break;
    case 'commander': events = commander(notes, rng, fast); break;
  }
  events.sort((a, b) => a.beat - b.beat);
  return { name, beats: LOOP_BEATS, once: false, events };
}

export function notesDue(loop: MusicLoop, fromBeat: number, toBeat: number): { note: NoteEvent; beat: number }[] {
  const from = Math.max(0, fromBeat);
  if (!Number.isFinite(fromBeat) || !Number.isFinite(toBeat) || from >= toBeat || !(loop.beats > 0)) return [];
  const first = Math.floor(from / loop.beats);
  const last = loop.once ? 1 : Math.ceil(toBeat / loop.beats);
  if (!Number.isSafeInteger(first) || !Number.isSafeInteger(last)) return [];

  const due: { note: NoteEvent; beat: number }[] = [];
  for (let lap = first; lap < last; lap++) {
    const start = lap * loop.beats;
    for (const note of loop.events) {
      const beat = start + note.beat;
      if (beat >= from && beat < toBeat) due.push({ note, beat });
    }
  }
  return due;
}

const envelopes = {
  hold: { attack: 0.56, peak: 0.055, release: 0.84 },
  flute: { attack: 0.055, peak: 0.072, release: 0.21 },
  drum: { attack: 0.006, peak: 0.16, release: 0.105 },
  bass: { attack: 0.032, peak: 0.052, release: 0.14 },
  pluck: { attack: 0.012, peak: 0.065, release: 0.20 },
  tick: { attack: 0.004, peak: 0.042, release: 0.072 },
  high: { attack: 0.065, peak: 0.038, release: 0.42 },
} as const satisfies Record<NoteEvent['kind'], { attack: number; peak: number; release: number }>;

export function envelope(kind: NoteEvent['kind'], lengthSeconds: number) {
  const length = Number.isFinite(lengthSeconds) ? Math.max(0, lengthSeconds) : 0;
  const { attack, peak, release } = envelopes[kind];
  const scale = Math.min(1, length / (attack + release));
  return { attack: attack * scale, peak, release: release * scale };
}

const waves: Readonly<Record<PitchedKind, OscillatorType>> = {
  hold: 'sine', flute: 'sine', bass: 'square', pluck: 'triangle', high: 'sine',
};

const filters: Readonly<Partial<Record<NoteEvent['kind'], { type: BiquadFilterType; hz: number }>>> = {
  drum: { type: 'lowpass', hz: 255 },
  tick: { type: 'bandpass', hz: 1480 },
  bass: { type: 'lowpass', hz: 430 },
};

const noiseBuffers = new WeakMap<BaseAudioContext, AudioBuffer>();

function noiseBuffer(context: BaseAudioContext): AudioBuffer {
  const cached = noiseBuffers.get(context);
  if (cached) return cached;
  const buffer = context.createBuffer(1, 12_000, 12_000);
  const samples = buffer.getChannelData(0);
  const rng = rngNew(77010);
  for (let i = 0; i < samples.length; i++) samples[i] = 2 * rnd(rng) - 1;
  noiseBuffers.set(context, buffer);
  return buffer;
}

type MusicVoice = Readonly<{ source: AudioScheduledSourceNode; gain: GainNode; from: number; until: number }>;

export function playNote(context: BaseAudioContext, output: AudioNode, note: NoteEvent, at: number, secondsPerBeat: number,
  onEnded?: () => void): MusicVoice | null {
  const length = note.length * secondsPerBeat;
  const until = at + length;
  if (!Number.isFinite(until) || length <= 0 || at < 0 || !Number.isFinite(note.strength) || note.strength <= 0) return null;
  if ('hz' in note && (!Number.isFinite(note.hz) || note.hz <= 0)) return null;

  let source: AudioScheduledSourceNode;
  let offset = 0;
  if ('hz' in note) {
    const oscillator = context.createOscillator();
    oscillator.type = waves[note.kind];
    oscillator.frequency.setValueAtTime(note.hz, at);
    source = oscillator;
  } else {
    const noise = context.createBufferSource();
    noise.buffer = noiseBuffer(context);
    noise.loop = true;
    offset = (note.beat * 0.137) % noise.buffer.duration;
    source = noise;
  }

  const shape = envelope(note.kind, length);
  const peak = shape.peak * Math.min(1, note.strength);
  const gain = context.createGain();
  const attackEnd = at + shape.attack;
  gain.gain.setValueAtTime(0, at);
  gain.gain.linearRampToValueAtTime(peak, attackEnd);
  if (until - shape.release > attackEnd) gain.gain.setValueAtTime(peak, until - shape.release);
  gain.gain.linearRampToValueAtTime(0, until);

  const profile = filters[note.kind];
  const filter = profile && context.createBiquadFilter();
  if (filter && profile) {
    filter.type = profile.type;
    filter.frequency.value = profile.hz;
    filter.Q.value = 0.65;
    source.connect(filter);
    filter.connect(gain);
  } else source.connect(gain);
  gain.connect(output);
  source.onended = () => {
    source.onended = null;
    source.disconnect();
    filter?.disconnect();
    gain.disconnect();
    onEnded?.();
  };
  if ('hz' in note) source.start(at);
  else (source as AudioBufferSourceNode).start(at, offset);
  source.stop(until);
  return { source, gain, from: at, until };
}

export type MusicState = {
  readonly context: BaseAudioContext;
  readonly output: AudioNode;
  readonly voices: Set<MusicVoice>;
  loop: MusicLoop | null;
  startedAt: number;
  nextBeat: number;
  cancelTimer: (() => void) | undefined;
};

export function musicNew(context: BaseAudioContext, output: AudioNode = context.destination): MusicState {
  return {
    context, output, voices: new Set(), loop: null, startedAt: context.currentTime, nextBeat: 0, cancelTimer: undefined,
  };
}

const LOOKAHEAD_SECONDS = 0.2;

export function musicTick(state: MusicState): void {
  const { context, output, loop, startedAt, voices } = state;
  if (!loop || context.state !== 'running') return;

  const secondsPerBeat = 60 / TRACKS[loop.name].bpm;
  const now = context.currentTime;
  const from = Math.max(state.nextBeat, (now - startedAt) / secondsPerBeat);
  const to = (now + LOOKAHEAD_SECONDS - startedAt) / secondsPerBeat;
  if (to <= from || (loop.once && from >= loop.beats)) return;
  state.nextBeat = to;
  for (const { note, beat } of notesDue(loop, from, to)) {
    const at = Math.max(now, startedAt + beat * secondsPerBeat);
    const voice = playNote(context, output, note, at, secondsPerBeat, () => {
      if (voice) voices.delete(voice);
    });
    if (voice) voices.add(voice);
  }
}

function releaseVoices(state: MusicState): void {
  const { context, voices } = state;
  const now = context.currentTime;
  if (context.state !== 'closed') {
    for (const { source, gain, from, until } of voices) {
      if (until <= now) continue;
      if (from >= now || context.state !== 'running') {
        source.stop(now);
      } else {
        const end = Math.min(until, now + 0.045);
        const level = gain.gain;
        if (typeof level.cancelAndHoldAtTime === 'function') level.cancelAndHoldAtTime(now);
        else {
          const value = level.value;
          level.cancelScheduledValues(now);
          level.setValueAtTime(value, now);
        }
        level.linearRampToValueAtTime(0, end);
        source.stop(end);
      }
    }
  }
  voices.clear();
}

export function setTrack(state: MusicState, name: TrackName, seed: number): void {
  if (state.loop?.name === name) return;
  releaseVoices(state);
  state.loop = makeLoop(name, seed);
  state.startedAt = state.context.currentTime + 0.02;
  state.nextBeat = 0;
  if (state.cancelTimer) musicTick(state);
}

export type MusicTimer = (tick: () => void, intervalMs: number) => () => void;

export function startMusic(state: MusicState, every: MusicTimer): void {
  if (state.cancelTimer) return;
  const cancel = every(() => {
    if (state.cancelTimer) musicTick(state);
  }, 50);
  state.cancelTimer = cancel;
  musicTick(state);
}

export function stopMusic(state: MusicState): void {
  const cancel = state.cancelTimer;
  state.cancelTimer = undefined;
  cancel?.();
  releaseVoices(state);
}
