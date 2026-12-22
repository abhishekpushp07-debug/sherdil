import type { World } from '../core/types.ts';

export type PromptId = 'tut.move' | 'tut.josh' | 'tut.cover' | 'tut.red';

export type TutState = Readonly<{
  active: PromptId | null;
  age: number;
  seen: readonly string[];
}>;

export function tutStart(seen: readonly string[]): TutState {
  return { active: null, age: 0, seen: [...seen] };
}

export function tutStep(state: TutState, _world: Readonly<World>, _moved: boolean, _dt: number): TutState {
  return state;
}
