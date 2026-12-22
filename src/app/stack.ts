import type { ScreenDef } from './screens.ts';

type ScreenId = ScreenDef['id'];
export type Stack = readonly [ScreenId, ...ScreenId[]];

export function top(stack: Stack): ScreenId {
  return stack[stack.length - 1]!;
}

export function push(stack: Stack, id: ScreenId): Stack {
  return top(stack) === id ? [...stack] : [...stack, id];
}
