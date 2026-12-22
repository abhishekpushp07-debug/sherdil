import { vision } from '../core/combat.ts';
import { ENEMIES } from '../core/data/enemies.ts';
import { dist2 } from '../core/geom.ts';
import type { EnemyKind, World } from '../core/types.ts';
import type { Save } from './save.ts';

export type PromptId = 'tut.move' | 'tut.josh' | 'tut.cover' | 'tut.red' | `foe.${EnemyKind}`;

export type TutState = Readonly<{
  seen: readonly string[];
  movedSeconds: number;
  gap: number;
  cardArrow: boolean;
}> & (
  | Readonly<{ active: null; age: 0 }>
  | Readonly<{ active: PromptId; age: number; seconds: number; start: PromptStart; done: PromptTrigger['done'] }>
);

type PromptStart = Readonly<{ kills: number; joshCollected: number; movedSeconds: number }>;

type Prompt = Readonly<{
  id: PromptId;
  seconds: number;
  done?: (world: Readonly<World>, start: PromptStart, movedSeconds: number) => boolean;
}>;

export type PromptTrigger = Prompt & Readonly<{ when: (world: Readonly<World>) => boolean }>;

const defaultTriggers: readonly PromptTrigger[] = [
  {
    id: 'tut.red', seconds: 6,
    when: world => world.blasts.some(blast => blast.side === 'them') || world.enemies.some(enemy => enemy.aimAt !== null),
  },
  {
    id: 'tut.move', seconds: 8,
    when: world => world.m.id === 1 && world.tick > 0,
    done: (_world, start, movedSeconds) => movedSeconds - start.movedSeconds >= 1,
  },
  {
    id: 'tut.josh', seconds: 6,
    when: world => world.pickups.some(({ kind, pos }) => kind === 'josh' && dist2(pos, world.p.pos) <= 220 ** 2),
    done: (world, start) => world.stats.joshCollected > start.joshCollected,
  },
  {
    id: 'tut.cover', seconds: 6,
    when: world => world.m.obstacles.some(({ kind, pos }) => kind === 'rock' && dist2(pos, world.p.pos) <= 250 ** 2)
      && (world.shots.some(shot => shot.side === 'them') || world.enemies.some(enemy => enemy.aimAt !== null)),
  },
];

const foePrompts = (Object.keys(ENEMIES) as EnemyKind[]).map(kind => ({ kind, id: `foe.${kind}` as const, seconds: 4 }));
const promptGap = 2;
const timeEpsilon = 1e-9;

function nearbyFoePrompts(world: Readonly<World>, seen: readonly string[]): readonly (typeof foePrompts[number])[] {
  if (world.enemies.length === 0 || foePrompts.every(({ id }) => seen.includes(id))) return [];
  const rangeSquared = Math.min(420, vision(world)) ** 2;
  const nearby = new Set<EnemyKind>();
  for (const enemy of world.enemies) {
    if (enemy.hp > 0 && !nearby.has(enemy.kind) && dist2(enemy.pos, world.p.pos) <= rangeSquared) nearby.add(enemy.kind);
  }
  return foePrompts.filter(({ kind, id }) => nearby.has(kind) && !seen.includes(id));
}

export function tutStart(seen: readonly string[]): TutState {
  return { active: null, age: 0, cardArrow: false, gap: 0, movedSeconds: 0, seen: [...new Set(seen)] };
}

export function tutSeen(state: TutState, save: Save): Save {
  return { ...save, seen: [...new Set([...save.seen, ...state.seen])] };
}

export function timeScale(state: TutState): 0.5 | 1 {
  return state.active === 'tut.red' && state.age + timeEpsilon < 1 ? 0.5 : 1;
}

function showPrompt(state: TutState, world: Readonly<World>, trigger: Prompt, movedSeconds: number): TutState {
  const { kills, joshCollected } = world.stats;
  return {
    ...state, active: trigger.id, age: 0, seconds: trigger.seconds, gap: 0, movedSeconds,
    seen: [...state.seen, trigger.id],
    start: { kills, joshCollected, movedSeconds }, done: trigger.done,
  };
}

export function tutStep(
  state: TutState,
  world: Readonly<World>,
  moved: boolean,
  dt: number,
  triggers: readonly PromptTrigger[] = defaultTriggers,
): TutState {
  if (world.status === 'choosing') {
    return state.seen.includes('cards') ? state : { ...state, cardArrow: true, seen: [...state.seen, 'cards'] };
  }
  if (state.cardArrow) return { ...state, cardArrow: false };
  if (world.status !== 'playing') return state;
  const elapsed = Number.isFinite(dt) && dt > 0 ? dt : 0;
  const movedSeconds = state.movedSeconds + (moved ? elapsed : 0);
  if (!state.seen.includes('tut.red')) {
    const warning = triggers.find(({ id }) => id === 'tut.red');
    if (warning?.when(world)) return showPrompt(state, world, warning, movedSeconds);
  }
  if (state.active !== null) {
    const { seconds, start, done, ...previous } = state;
    const age = state.age + elapsed;
    if (age + timeEpsilon >= seconds || done?.(world, start, movedSeconds)) {
      return { ...previous, active: null, age: 0, gap: promptGap, movedSeconds };
    }
    return elapsed > 0 ? { ...state, age, movedSeconds } : state;
  }
  const remainingGap = state.gap - elapsed;
  const gap = remainingGap > timeEpsilon ? remainingGap : 0;
  if (gap === 0) {
    const next = triggers.find(({ id, when }) => id !== 'tut.red' && !state.seen.includes(id) && when(world))
      ?? (triggers === defaultTriggers ? nearbyFoePrompts(world, state.seen)[0] : undefined);
    if (next) return showPrompt(state, world, next, movedSeconds);
  }
  return gap === state.gap && movedSeconds === state.movedSeconds ? state : { ...state, gap, movedSeconds };
}
