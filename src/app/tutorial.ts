import type { World } from '../core/types.ts';

export type PromptId = 'tut.move' | 'tut.josh' | 'tut.cover' | 'tut.red';

export type TutState = Readonly<{
  active: PromptId | null;
  age: number;
  seen: readonly string[];
}>;

export type PromptTrigger = Readonly<{
  id: PromptId;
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
  _dt: number,
  triggers: readonly PromptTrigger[] = defaultTriggers,
): TutState {
  if (state.active !== null) return state;
  const next = triggers.find(({ id, when }) => !state.seen.includes(id) && when(world));
  return next ? { ...state, active: next.id, age: 0 } : state;
}
