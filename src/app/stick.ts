import type { Input } from '../core/types.ts';

/** A pointer stick whose positions use the game's logical coordinate system. */
export type Stick =
  | { readonly kind: 'off' }
  | { readonly kind: 'on'; readonly id: number; readonly ox: number; readonly oy: number; readonly x: number; readonly y: number };

export const STICK_OFF: Stick = Object.freeze({ kind: 'off' });
export const FULL = 60;

export function stickDown(stick: Stick, id: number, x: number, y: number): Stick {
  if (stick.kind === 'on') return stick;
  return { kind: 'on', id, ox: x, oy: y, x, y };
}

export function stickMove(stick: Stick, id: number, x: number, y: number): Stick {
  if (stick.kind === 'off' || stick.id !== id) return stick;
  return { ...stick, x, y };
}

export function stickVector(stick: Stick): Pick<Input, 'mx' | 'my'> {
  if (stick.kind === 'off') return { mx: 0, my: 0 };
  return { mx: (stick.x - stick.ox) / FULL, my: (stick.y - stick.oy) / FULL };
}
