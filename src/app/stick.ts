import type { Input, Rect, Status } from '../core/types.ts';

/** A pointer stick whose positions use the game's logical coordinate system. */
export type Stick =
  | { readonly kind: 'off' }
  | { readonly kind: 'on'; readonly id: number; readonly ox: number; readonly oy: number; readonly x: number; readonly y: number };

export type StickEvent = {
  readonly kind: 'down' | 'move' | 'up' | 'cancel';
  readonly id: number;
  readonly x: number;
  readonly y: number;
};

export const STICK_OFF: Stick = Object.freeze({ kind: 'off' });
export const FULL = 60;
export const DEAD = 8;
export const LEASH = 90;

export function stickDown(stick: Stick, id: number, x: number, y: number): Stick {
  if (stick.kind === 'on') return stick;
  return { kind: 'on', id, ox: x, oy: y, x, y };
}

export function stickDownUnless(stick: Stick, event: StickEvent, blocked: readonly Rect[]): Stick {
  if (event.kind !== 'down') return stick;
  const { id, x, y } = event;
  if (blocked.some(({ x: left, y: top, w, h }) => x >= left && x <= left + w && y >= top && y <= top + h)) return stick;
  return stickDown(stick, id, x, y);
}

export function stickMove(stick: Stick, id: number, x: number, y: number): Stick {
  if (stick.kind === 'off' || stick.id !== id) return stick;
  const dx = x - stick.ox, dy = y - stick.oy;
  const distance = Math.hypot(dx, dy);
  if (distance <= LEASH) return { ...stick, x, y };
  const ratio = LEASH / distance;
  return { ...stick, ox: x - dx * ratio, oy: y - dy * ratio, x, y };
}

export function stickUp(stick: Stick, id: number): Stick {
  return stick.kind === 'on' && stick.id === id ? STICK_OFF : stick;
}

export function releaseAll(): Stick {
  return STICK_OFF;
}

export function stickAllowed(status: Status, paused: boolean): boolean {
  return !paused && status !== 'choosing';
}

export function gateStick(stick: Stick, status: Status, paused: boolean): Stick {
  return stickAllowed(status, paused) ? stick : STICK_OFF;
}

export function stickEvent(stick: Stick, event: StickEvent): Stick {
  switch (event.kind) {
    case 'down': return stickDown(stick, event.id, event.x, event.y);
    case 'move': return stickMove(stick, event.id, event.x, event.y);
    case 'up':
    case 'cancel': return stickUp(stick, event.id);
  }
}

export function stickVector(stick: Stick): Pick<Input, 'mx' | 'my'> {
  if (stick.kind === 'off') return { mx: 0, my: 0 };
  const dx = stick.x - stick.ox, dy = stick.y - stick.oy;
  const distance = Math.hypot(dx, dy);
  if (distance < DEAD) return { mx: 0, my: 0 };
  const scale = Math.max(FULL, distance);
  const mx = dx / scale, my = dy / scale;
  const length = Math.hypot(mx, my);
  // Division can leave a unit vector a fraction above one.
  return length > 1 ? { mx: mx / length, my: my / length } : { mx, my };
}
