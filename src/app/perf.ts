export type PerfWindow = readonly number[];
type PerfSummary = Readonly<{ avg: number; p95: number }>;

const samples = 120;

export function addSample(historyMs: PerfWindow, ms: number): PerfWindow {
  if (!Number.isFinite(ms) || ms < 0) return historyMs;
  return [...historyMs.slice(Math.max(0, historyMs.length - samples + 1)), ms];
}

export function summary(historyMs: PerfWindow): PerfSummary {
  if (!historyMs.length) return { avg: 0, p95: 0 };
  const sorted = [...historyMs].sort((left, right) => left - right);
  return {
    avg: historyMs.reduce((total, ms) => total + ms, 0) / historyMs.length,
    p95: sorted[Math.ceil(0.95 * sorted.length) - 1]!,
  };
}

export function timed(historyMs: PerfWindow, now: () => number, work: () => void, on: boolean): PerfWindow {
  if (!on) {
    work();
    return historyMs;
  }
  const start = now();
  work();
  return addSample(historyMs, now() - start);
}

type Perf = {
  tickMs: PerfWindow;
  drawMs: PerfWindow;
  since: number | null;
  ticks: number;
  frames: number;
  tps: number;
  fps: number;
  labels: readonly string[] | null;
};

export function perfNew(): Perf {
  return { tickMs: [], drawMs: [], since: null, ticks: 0, frames: 0, tps: 0, fps: 0, labels: null };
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

export function overlayText(tick: PerfSummary, draw: PerfSummary, tps: number, fps: number): readonly string[] {
  return [
    `${Math.round(tps)} TPS   ${Math.round(fps)} FPS`,
    `Step avg ${tick.avg.toFixed(1)} ms   p95 ${tick.p95.toFixed(1)} ms`,
    `Draw CPU avg ${draw.avg.toFixed(1)} ms   p95 ${draw.p95.toFixed(1)} ms`,
  ];
}
