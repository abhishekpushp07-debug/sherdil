import type { ScreenDef } from './screens.ts';
import { pop, push, replace, top, type Stack } from './stack.ts';

type ScreenId = ScreenDef['id'];

export type Command =
  | { readonly kind: 'stay' }
  | { readonly kind: 'push'; readonly id: ScreenId }
  | { readonly kind: 'pop' }
  | { readonly kind: 'replace'; readonly id: ScreenId };

export type Controller = {
  enter(): void;
  leave(): void;
  action(content: string): Command;
};

export type RouterState = {
  readonly stack: Stack;
  readonly controllers: Readonly<Record<ScreenId, Controller | undefined>>;
};

function controllerAt(state: RouterState, id: ScreenId): Controller | undefined {
  return Object.hasOwn(state.controllers, id) ? state.controllers[id] : undefined;
}

export function dispatch(state: RouterState, content: string): RouterState {
  const id = top(state.stack);
  const current = controllerAt(state, id);
  if (!current) return state;

  const command = current.action(content);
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
