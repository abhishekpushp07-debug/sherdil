/** A pointer stick whose positions use the game's logical coordinate system. */
export type Stick =
  | { readonly kind: 'off' }
  | { readonly kind: 'on'; readonly id: number; readonly ox: number; readonly oy: number; readonly x: number; readonly y: number };

export const STICK_OFF: Stick = Object.freeze({ kind: 'off' });

export function stickDown(stick: Stick, id: number, x: number, y: number): Stick {
  if (stick.kind === 'on') return stick;
  return { kind: 'on', id, ox: x, oy: y, x, y };
}
