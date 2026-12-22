export const TRIBUTE_MS = 3000;

export function canLeave(openedAt: number, now: number): boolean {
  return Number.isFinite(openedAt) && Number.isFinite(now) && now - openedAt >= TRIBUTE_MS;
}
