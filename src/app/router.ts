import type { Ctx } from '../render/primitives.ts';
import { hitTest, SCREENS, type ScreenDef } from './screens.ts';
import { FADE_MS, pop, push, replace, top, type Stack } from './stack.ts';

type ScreenId = ScreenDef['id'];

export type Command =
  | { readonly kind: 'stay' }
  | { readonly kind: 'push'; readonly id: ScreenId }
  | { readonly kind: 'pop' }
  | { readonly kind: 'replace'; readonly id: ScreenId };

export type Controller = {
  enter(): void;
  leave(): void;
  action(content: string, x?: number, y?: number, nowMs?: number): Command;
  draw?(ctx: Ctx, nowMs: number): void;
};

export type RouterState = {
  readonly stack: Stack;
  readonly controllers: Readonly<Record<ScreenId, Controller | undefined>>;
  readonly screens?: readonly ScreenDef[];
  readonly changedAt?: number;
  readonly pressed?: { readonly content: string; readonly at: number } | null;
};

function controllerAt(state: RouterState, id: ScreenId): Controller | undefined {
  return Object.hasOwn(state.controllers, id) ? state.controllers[id] : undefined;
}

export function dispatch(state: RouterState, content: string, x?: number, y?: number, nowMs?: number): RouterState {
  const id = top(state.stack);
  const current = controllerAt(state, id);
  if (!current) return state;

  const command = current.action(content, x, y, nowMs);
  let stack: Stack;
  switch (command.kind) {
    case 'stay': return state;
    case 'push': stack = push(state.stack, command.id); break;
    case 'pop': stack = pop(state.stack); break;
    case 'replace': stack = replace(state.stack, command.id); break;
  }

  const nextId = top(stack);
  if (nextId === id) return stack.length === state.stack.length ? state : { ...state, stack };
  const next = controllerAt(state, nextId);
  if (!next) return state;
  current.leave();
  next.enter();
  return { ...state, stack };
}

export function tap(state: RouterState, x: number, y: number, nowMs: number): RouterState {
  if (state.changedAt !== undefined && nowMs - state.changedAt < FADE_MS) return state;
  const id = top(state.stack);
  const screen = (state.screens ?? SCREENS).find(candidate => candidate.id === id);
  if (!screen) return state;
  const content = hitTest(screen, x, y);
  if (content === null) return state;

  const next = dispatch(state, content, x, y, nowMs);
  if (top(next.stack) !== id) return { ...next, changedAt: nowMs, pressed: null };
  return { ...next, pressed: { content, at: nowMs } };
}
