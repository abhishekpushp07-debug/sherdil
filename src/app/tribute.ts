import type { Command, Controller } from './router.ts';

export const TRIBUTE_MS = 3000;

export function canLeave(openedAt: number, now: number): boolean {
  return Number.isFinite(openedAt) && Number.isFinite(now) && now - openedAt >= TRIBUTE_MS;
}

export function touch(openedAt: number, now: number): Command {
  return canLeave(openedAt, now) ? { kind: 'replace', id: 'title' } : { kind: 'stay' };
}

export const tributeController: Controller = {
  enter() {},
  leave() {},
  action() { return { kind: 'stay' }; },
};
