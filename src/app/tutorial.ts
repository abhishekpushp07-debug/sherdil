import { dist2 } from '../core/geom.ts';
import type { World } from '../core/types.ts';
import type { Save } from './save.ts';

export type PromptId = 'tut.move' | 'tut.josh' | 'tut.cover' | 'tut.red';

export type TutState = Readonly<{
  seen: readonly string[];
  movedSeconds: number;
}> & (
  | Readonly<{ active: null; age: 0 }>
  | Readonly<{ active: PromptId; age: number; seconds: number; start: PromptStart; done: PromptTrigger['done'] }>
);

type PromptStart = Readonly<{ kills: number; joshCollected: number; movedSeconds: number }>;

export type PromptTrigger = Readonly<{
  id: PromptId;
  seconds: number;
  when: (world: Readonly<World>) => boolean;
  done?: (world: Readonly<World>, start: PromptStart, movedSeconds: number) => boolean;
}>;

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

export function tutStart(seen: readonly string[]): TutState {
  return { active: null, age: 0, movedSeconds: 0, seen: [...new Set(seen)] };
}

export function tutSeen(state: TutState, save: Save): Save {
  return { ...save, seen: [...new Set([...save.seen, ...state.seen])] };
}

function showPrompt(state: TutState, world: Readonly<World>, trigger: PromptTrigger, movedSeconds: number): TutState {
  const { kills, joshCollected } = world.stats;
  return {
    ...state, active: trigger.id, age: 0, seconds: trigger.seconds, movedSeconds,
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
  if (world.status !== 'playing') return state;
  const elapsed = Number.isFinite(dt) && dt > 0 ? dt : 0;
  const movedSeconds = state.movedSeconds + (moved ? elapsed : 0);
  if (state.active !== null) {
    if (state.active !== 'tut.red' && !state.seen.includes('tut.red')) {
      const warning = triggers.find(({ id }) => id === 'tut.red');
      if (warning?.when(world)) return showPrompt(state, world, warning, movedSeconds);
    }
    const { seconds, start, done, ...previous } = state;
    const age = state.age + elapsed;
    if (age >= seconds || done?.(world, start, movedSeconds)) {
      return { ...previous, active: null, age: 0, movedSeconds };
    }
    return elapsed > 0 ? { ...state, age, movedSeconds } : state;
  }
  const next = triggers.find(({ id, when }) => !state.seen.includes(id) && when(world));
  if (next) return showPrompt(state, world, next, movedSeconds);
  return movedSeconds === state.movedSeconds ? state : { ...state, movedSeconds };
}
