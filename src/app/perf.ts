export type PerfWindow = readonly number[];
type PerfSummary = Readonly<{ avg: number; p95: number }>;

const samples = 120;

export function addSample(window: PerfWindow, ms: number): PerfWindow {
  if (!Number.isFinite(ms) || ms < 0) return window;
  return [...window.slice(Math.max(0, window.length - samples + 1)), ms];
}

export function summary(window: PerfWindow): PerfSummary {
  if (!window.length) return { avg: 0, p95: 0 };
  const sorted = [...window].sort((left, right) => left - right);
  return {
    avg: window.reduce((total, ms) => total + ms, 0) / window.length,
    p95: sorted[Math.ceil(0.95 * sorted.length) - 1]!,
  };
}

export function timed(window: PerfWindow, now: () => number, work: () => void, on: boolean): PerfWindow {
  if (!on) {
    work();
    return window;
  }
  const start = now();
  work();
  return addSample(window, now() - start);
}

type Perf = {
  tickMs: PerfWindow;
  drawMs: PerfWindow;
  since: number | null;
  ticks: number;
  frames: number;
  tps: number;
  fps: number;
};

export function perfNew(): Perf {
  return { tickMs: [], drawMs: [], since: null, ticks: 0, frames: 0, tps: 0, fps: 0 };
}

/** Counts completed playing frames between two RAF timestamps. */
export function perfFrame(perf: Perf, now: number): boolean {
  if (perf.since === null) {
    perf.since = now;
    perf.ticks = perf.frames = 0;
    return false;
  }
  perf.frames++;
  const elapsed = now - perf.since;
  if (elapsed < 500) return false;
  perf.tps = perf.ticks * 1000 / elapsed;
  perf.fps = perf.frames * 1000 / elapsed;
  perf.since = now;
  perf.ticks = perf.frames = 0;
  return true;
}
