import design from '../../design/sfx.json' with { type: 'json' };
import type { PickupKind, SaathiKind } from '../core/types.ts';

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

// The current mixer still imports only the mapping functions above.
const rows = design as readonly RecipeRow[];
export const SFX_NAMES: readonly SfxName[] = /* @__PURE__ */ (() => Object.freeze(rows.map(row => row.name)))();
export const RECIPES: Readonly<Record<SfxName, Recipe>> = /* @__PURE__ */ (() =>
  Object.freeze(Object.fromEntries(rows.map(row => [row.name, row]))) as Readonly<Record<SfxName, Recipe>>)();

export function playRecipe(context: BaseAudioContext, recipe: Recipe, volume = 1): boolean {
  const gain = recipe.gain * Math.min(1, volume);
  if (!Number.isFinite(gain) || gain <= 0 || recipe.wave === 'noise') return false;
  const start = context.currentTime;
  const end = start + recipe.secs;
  const oscillator = context.createOscillator();
  oscillator.type = recipe.wave;
  oscillator.frequency.setValueAtTime(recipe.from, start);
  oscillator.frequency.exponentialRampToValueAtTime(recipe.to, end);

  const envelope = context.createGain();
  const floor = Math.min(0.0001, gain);
  envelope.gain.setValueAtTime(floor, start);
  envelope.gain.exponentialRampToValueAtTime(gain, start + 0.004);
  envelope.gain.exponentialRampToValueAtTime(floor, end);
  oscillator.connect(envelope);
  envelope.connect(context.destination);
  oscillator.onended = () => {
    oscillator.disconnect();
    envelope.disconnect();
  };
  oscillator.start(start);
  oscillator.stop(end);
  return true;
}
