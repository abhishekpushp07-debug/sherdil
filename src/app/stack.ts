import type { ScreenDef } from './screens.ts';

type ScreenId = ScreenDef['id'];
export type Stack = readonly [ScreenId, ...ScreenId[]];

export function top(stack: Stack): ScreenId {
  return stack[stack.length - 1]!;
}

export function push(stack: Stack, id: ScreenId): Stack {
  return top(stack) === id ? [...stack] : [...stack, id];
}

export function pop(stack: Stack): Stack {
  const [first, ...rest] = stack;
  rest.pop();
  return [first, ...rest];
}

export function replace(stack: Stack, id: ScreenId): Stack {
  if (stack.length === 1) return [id];
  const [first, ...rest] = stack;
  rest.pop();
  return [first, ...rest, id];
}

export const FADE_MS = 120;

export function fadeAlpha(elapsedMs: number): number {
  if (!(elapsedMs > 0)) return 0;
  return Math.min(1, elapsedMs / FADE_MS);
}
