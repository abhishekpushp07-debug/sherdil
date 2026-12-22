import design from '../../design/sfx.json' with { type: 'json' };
import type { PickupKind, SaathiKind, Vec } from '../core/types.ts';

export function saathiSound(kind: SaathiKind): 'fire' | 'fire_lmg' | null {
  switch (kind) {
    case 'rifle':
    case 'medic': return 'fire';
    case 'gunner': return 'fire_lmg';
    case 'marksman': return null; // Its rail event already supplies the sound.
  }
}

export function pickupSound(kind: PickupKind): 'gussa' | 'tiranga' | 'plane' | 'flare' | 'pickup' | 'josh' {
  switch (kind) {
    case 'gussa':
    case 'tiranga':
    case 'josh': return kind;
    case 'hawai': return 'plane';
    case 'roshni': return 'flare';
    case 'dawai':
    case 'goli': return 'pickup';
  }
}

export type SfxName =
  | 'fire' | 'fire_lmg' | 'rail' | 'lob' | 'whistle' | 'boom' | 'boom_big' | 'blade'
  | 'kill' | 'kill_big' | 'hurt' | 'low' | 'josh' | 'pickup' | 'levelup' | 'card'
  | 'gussa' | 'tiranga' | 'plane' | 'flare' | 'warn' | 'aim' | 'drone' | 'mg'
  | 'boulder' | 'crack' | 'goal' | 'leak' | 'shield' | 'win' | 'lose' | 'star'
  | 'coin' | 'tap' | 'locked' | 'buy' | 'medal' | 'radio' | 'step_snow' | 'wind';

export type Recipe = Readonly<{
  wave: OscillatorType | 'noise';
  from: number;
  to: number;
  secs: number;
  gain: number;
  maxPerSecond: number;
}>;

type RecipeRow = Recipe & Readonly<{ name: SfxName; when: string }>;

const rows = design as readonly RecipeRow[];
export const SFX_NAMES: readonly SfxName[] = /* @__PURE__ */ (() => Object.freeze(rows.map(row => row.name)))();
export const RECIPES: Readonly<Record<SfxName, Recipe>> = /* @__PURE__ */ (() =>
  Object.freeze(Object.fromEntries<Recipe>(rows.map(row => [row.name, row])) as Record<SfxName, Recipe>))();

const noiseBuffers = /* @__PURE__ */ new WeakMap<BaseAudioContext, Map<number, AudioBuffer>>();

function noiseBuffer(context: BaseAudioContext, duration: number): AudioBuffer {
  let buffers = noiseBuffers.get(context);
  if (!buffers) {
    buffers = new Map();
    noiseBuffers.set(context, buffers);
  }
  const cached = buffers.get(duration);
  if (cached) return cached;

  const rate = context.sampleRate;
  const buffer = context.createBuffer(1, Math.ceil(rate * duration), rate);
  const samples = buffer.getChannelData(0);
  let seed = 7291;
  for (let i = 0; i < samples.length; i++) {
    seed = (Math.imul(seed, 1664525) + 1013904223) | 0;
    samples[i] = seed / 2147483648;
  }
  buffers.set(duration, buffer);
  return buffer;
}

export function playRecipe(context: BaseAudioContext, recipe: Recipe, volume = 1): boolean {
  const gain = recipe.gain * Math.min(1, volume);
  if (!Number.isFinite(gain) || gain <= 0) return false;
  const start = context.currentTime;
  const end = start + recipe.secs;
  let source: AudioScheduledSourceNode;
  let filter: BiquadFilterNode | undefined;
  let pitch: AudioParam;
  if (recipe.wave === 'noise') {
    const player = context.createBufferSource();
    player.buffer = noiseBuffer(context, recipe.secs);
    filter = context.createBiquadFilter();
    filter.type = 'lowpass';
    pitch = filter.frequency;
    source = player;
  } else {
    const oscillator = context.createOscillator();
    oscillator.type = recipe.wave;
    pitch = oscillator.frequency;
    source = oscillator;
  }
  pitch.setValueAtTime(recipe.from, start);
  pitch.exponentialRampToValueAtTime(recipe.to, end);

  const envelope = context.createGain();
  const floor = Math.min(0.0001, gain);
  envelope.gain.setValueAtTime(floor, start);
  envelope.gain.exponentialRampToValueAtTime(gain, start + 0.004);
  envelope.gain.exponentialRampToValueAtTime(floor, end);
  if (filter) {
    source.connect(filter);
    filter.connect(envelope);
  } else source.connect(envelope);
  envelope.connect(context.destination);
  source.onended = () => {
    source.disconnect();
    filter?.disconnect();
    envelope.disconnect();
  };
  source.start(start);
  source.stop(end);
  return true;
}

type ContextTarget = 'running' | 'suspended';

// An optional output lets the field reuse its compressor, samples and pooled voices.
// The stand-alone listener and headless checks synthesize directly from the table.
export type Accent = 0 | 1 | 2 | 'timber';
type Voice = (name: SfxName, volume: number, accent?: Accent) => boolean;

export type SfxState = {
  readonly render: Voice | null;
  readonly makeContext: () => AudioContext | null;
  context: AudioContext | null;
  attempted: boolean;
  hidden: boolean;
  unlocked: boolean;
  transition: { target: ContextTarget; done: Promise<void> } | null;
  times: PlayTimes;
  master: number;
  sfx: number;
};

export function sfxNew(makeContext: () => AudioContext | null, render: Voice | null = null): SfxState {
  return { makeContext, render, context: null, attempted: false, hidden: false, unlocked: false, transition: null,
    times: {}, master: 1, sfx: 1 };
}

export function setVolume(state: SfxState, which: 'master' | 'sfx', value: number): void {
  state[which] = Number.isNaN(value) ? 0 : Math.min(1, Math.max(0, value));
}

export function setSoundOn(state: SfxState, on: boolean): void {
  setVolume(state, 'sfx', on ? 1 : 0);
}

function getContext(state: SfxState): AudioContext | null {
  if (state.attempted) return state.context;
  state.attempted = true;
  try {
    state.context = state.makeContext();
  } catch {
    // This device can run the game with no audio context.
  }
  return state.context;
}

function setContextState(state: SfxState, target: ContextTarget): Promise<void> {
  const { context, transition } = state;
  if (!context || context.state === 'closed') return Promise.resolve();
  if (transition?.target === target) return transition.done;
  if (!transition && context.state === target) return Promise.resolve();
  try {
    // A pending request can still change context.state. Queue its new target
    // through Web Audio even if the current value already matches.
    const request = target === 'running' ? context.resume() : context.suspend();
    const done = request.catch(() => {}).finally(() => {
      if (state.transition?.done === done) state.transition = null;
    });
    state.transition = { target, done };
    return done;
  } catch {
    return Promise.resolve();
  }
}

export function unlock(state: SfxState): Promise<void> {
  getContext(state);
  state.unlocked = true;
  // The browser needs the first resume to start in the gesture handler.
  return setContextState(state, state.hidden ? 'suspended' : 'running');
}

export function setHidden(state: SfxState, hidden: boolean): Promise<void> {
  state.hidden = hidden;
  if (!hidden && !state.unlocked) return Promise.resolve();
  return setContextState(state, hidden ? 'suspended' : 'running');
}

function isSfxName(name: string): name is SfxName {
  return Object.hasOwn(RECIPES, name);
}

export function play(
  state: SfxState, name: string, nowMs: number, position?: Readonly<Vec>, listener?: Readonly<Vec>, accent?: Accent,
): boolean {
  if (state.hidden || !isSfxName(name)) return false;
  const attenuation = position && listener ? loudness(Math.hypot(position.x - listener.x, position.y - listener.y)) : 1;
  const volume = state.master * state.sfx * attenuation;
  if (volume === 0) return false;
  const limit = allow(state.times, name, nowMs);
  if (!limit.allowed) return false;
  const context = getContext(state);
  if (!context || context.state !== 'running') return false;
  try {
    const started = state.render ? state.render(name, volume, accent) : playRecipe(context, RECIPES[name], volume);
    if (!started) return false;
    state.times = limit.times;
    return true;
  } catch {
    return false;
  }
}

export type PlayTimes = Readonly<Partial<Record<SfxName, readonly number[]>>>;

export function allow(times: PlayTimes, name: SfxName, nowMs: number): { allowed: boolean; times: PlayTimes } {
  if (!Number.isFinite(nowMs)) return { allowed: false, times };
  const previous = times[name] ?? [];
  if (previous.some(at => at > nowMs)) return { allowed: false, times };
  const recent = previous.filter(at => at > nowMs - 1000);
  const allowed = recent.length < RECIPES[name].maxPerSecond;
  if (allowed) recent.push(nowMs);
  return { allowed, times: { ...times, [name]: recent } };
}

export function loudness(distance: number): number {
  if (!(distance > 500)) return 1;
  return Math.max(0.25, 1 - 0.75 * (distance - 500) / 700);
}

export function heartbeat(low: boolean, tick: number): boolean {
  return low && tick > 0 && tick % 30 === 0;
}

export type UiSound = 'tap' | 'locked' | 'star' | 'coin' | 'buy' | 'medal';

export function uiSound(state: SfxState, kind: UiSound, step?: 0 | 1 | 2): boolean {
  const now = performance.now();
  // A first tap may precede completion of the browser's resume promise.
  if (state.transition?.target === 'running' && state.context?.state !== 'running') {
    if (state.hidden || !state.sfx || !state.master) return false;
    void state.transition.done.then(() => {
      const ready = performance.now();
      if (ready - now < 180) play(state, kind, ready, undefined, undefined, step);
    });
    return false;
  }
  return play(state, kind, now, undefined, undefined, step);
}
