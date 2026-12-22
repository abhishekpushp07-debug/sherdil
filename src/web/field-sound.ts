// Short procedural effects rendered once to reusable mono buffers.
const RATE = 24_000;

type Recipe = {
  length: number;
  snap: readonly [cutoff: number, gain: number, decay: number];
  body: readonly [cutoff: number, gain: number, decay: number];
  weight: readonly [pitch: number, gain: number, decay: number];
  reflections: readonly (readonly [delay: number, gain: number])[];
};

const FIELD = {
  fire: { length: 0.24, snap: [4400, 0.48, 0.012], body: [640, 0.29, 0.030], weight: [105, 0.085, 0.026], reflections: [[0.092, 0.15], [0.163, 0.055]] },
  rail: { length: 0.33, snap: [3450, 0.54, 0.017], body: [760, 0.36, 0.048], weight: [91, 0.12, 0.035], reflections: [[0.114, 0.17], [0.191, 0.062]] },
  boom: { length: 0.78, snap: [1750, 0.53, 0.041], body: [320, 0.66, 0.140], weight: [62, 0.23, 0.105], reflections: [[0.174, 0.17], [0.303, 0.080]] },
  kill: { length: 0.13, snap: [1800, 0.15, 0.012], body: [580, 0.34, 0.031], weight: [98, 0.055, 0.023], reflections: [] },
  hurt: { length: 0.23, snap: [1250, 0.19, 0.017], body: [430, 0.47, 0.051], weight: [76, 0.105, 0.042], reflections: [] },
  flare: { length: 0.61, snap: [5150, 0.15, 0.190], body: [970, 0.17, 0.134], weight: [110, 0, 0.016], reflections: [[0.115, 0.10]] },
  'step-snow': { length: 0.16, snap: [2940, 0.19, 0.030], body: [430, 0.10, 0.039], weight: [76, 0.021, 0.020], reflections: [[0.022, 0.23], [0.043, 0.12]] },
  'step-timber': { length: 0.15, snap: [1650, 0.09, 0.008], body: [520, 0.095, 0.021], weight: [183, 0.15, 0.032], reflections: [[0.014, 0.12]] },
} satisfies Record<string, Recipe>;

export type FieldSound = keyof typeof FIELD;

export function isFieldSound(name: string): name is FieldSound {
  return Object.hasOwn(FIELD, name);
}

export function makeFieldBuffer(context: BaseAudioContext, key: FieldSound): AudioBuffer {
  const { length, snap, body, weight, reflections } = FIELD[key];
  const buffer = context.createBuffer(1, Math.ceil(length * RATE), RATE);
  const pcm = buffer.getChannelData(0);
  const fastBlend = 1 - Math.exp(-2 * Math.PI * snap[0] / RATE);
  const slowBlend = 1 - Math.exp(-2 * Math.PI * body[0] / RATE);
  const snapDrop = Math.exp(-1 / (RATE * snap[2]));
  const bodyDrop = Math.exp(-1 / (RATE * body[2]));
  const weightDrop = Math.exp(-1 / (RATE * weight[2]));
  const pitchDrop = Math.exp(-1.1 / RATE);
  const attack = Math.ceil((key === 'flare' ? 0.017 : 0.0015) * RATE);

  let seed = key.charCodeAt(0) * 31 + key.length;
  let fast = 0, slow = 0, phase = 0;
  let pitch = 2 * Math.PI * weight[0] / RATE;
  let snapGain = snap[1], bodyGain = body[1], weightGain = weight[1];
  for (let i = 0; i < pcm.length; i++) {
    seed = (Math.imul(seed, 1664525) + 1013904223) | 0;
    const noise = seed / 2147483648;
    fast += (noise - fast) * fastBlend;
    slow += (noise - slow) * slowBlend;
    const transient = (fast - slow) * snapGain;
    const impact = slow * bodyGain + Math.sin(phase) * weightGain;
    pcm[i] = (transient + impact) * Math.min(1, i / attack);
    phase += pitch;
    pitch *= pitchDrop;
    snapGain *= snapDrop;
    bodyGain *= bodyDrop;
    weightGain *= weightDrop;
  }

  const taps = reflections.map(([delay, gain]) => ({ frames: Math.round(delay * RATE), gain }));
  const fade = Math.ceil(0.030 * RATE);
  // Read the dry samples in reverse order so the reflections cannot feed back.
  for (let i = pcm.length - 1; i >= 0; i--) {
    let sample = pcm[i]!;
    for (const { frames, gain } of taps) {
      const at = i - frames;
      if (at >= 6) sample += gain * (pcm[at]! + pcm[at - 3]! + pcm[at - 6]!) / 3;
    }
    pcm[i] = sample * Math.min(1, (pcm.length - 1 - i) / fade);
  }
  return buffer;
}
