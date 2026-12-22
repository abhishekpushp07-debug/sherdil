import type { World } from '../core/types.ts';

export type PromptId = 'tut.move' | 'tut.josh' | 'tut.cover' | 'tut.red';

export type TutState = Readonly<{
  seen: readonly string[];
}> & (
  | Readonly<{ active: null; age: 0 }>
  | Readonly<{ active: PromptId; age: number; seconds: number }>
);

export type PromptTrigger = Readonly<{
  id: PromptId;
  seconds: number;
  when: (world: Readonly<World>) => boolean;
}>;

const defaultTriggers: readonly PromptTrigger[] = [];

export function tutStart(seen: readonly string[]): TutState {
  return { active: null, age: 0, seen: [...seen] };
}

export function tutStep(
  state: TutState,
  world: Readonly<World>,
  _moved: boolean,
  dt: number,
  triggers: readonly PromptTrigger[] = defaultTriggers,
): TutState {
  if (world.status !== 'playing') return state;
  if (state.active !== null) {
    if (!Number.isFinite(dt) || dt <= 0) return state;
    const { seconds, ...prompt } = state;
    const age = state.age + dt;
    return age >= seconds ? { ...prompt, active: null, age: 0 } : { ...state, age };
  }
  const next = triggers.find(({ id, when }) => !state.seen.includes(id) && when(world));
  return next ? { ...state, active: next.id, age: 0, seconds: next.seconds } : state;
}
