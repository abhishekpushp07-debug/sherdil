const IST_OFFSET_MS = (5 * 60 + 30) * 60_000;

// Calendar timestamps are distinct from the monotonic animation clock.
export function wallTimeMs(): number { return Date.now(); }

export type Clock = { today(): string; now(): number };

export function todayIst(ms: number): string {
  const shifted = new Date(ms + IST_OFFSET_MS);
  const year = String(shifted.getUTCFullYear()).padStart(4, '0');
  const month = String(shifted.getUTCMonth() + 1).padStart(2, '0');
  const day = String(shifted.getUTCDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function systemClock(wall = wallTimeMs, timer = () => performance.now()): Clock {
  let latest = -Infinity;
  return {
    today: () => todayIst(wall()),
    now(): number {
      const next = timer();
      if (next > latest) latest = next;
      return latest;
    },
  };
}

// One wake-up at the next Indian midnight, even in reduced-motion menus.
// Recompute after every wake-up so a suspended phone can miss several days.
export function watchIstDay(changed: () => void, wall = wallTimeMs,
  schedule = (fn: () => void, ms: number) => {
    const timer = setTimeout(fn, ms);
    return () => clearTimeout(timer);
  }) {
  const day = 86_400_000;
  let cancel: (() => void) | undefined;
  let previous = todayIst(wall());
  function refresh() {
    cancel?.();
    const now = wall();
    const current = todayIst(now);
    const sinceMidnight = ((now + IST_OFFSET_MS) % day + day) % day;
    cancel = schedule(refresh, day - sinceMidnight);
    if (current === previous) return;
    previous = current;
    changed();
  }
  refresh();
  return { refresh, pause: () => cancel?.() };
}
