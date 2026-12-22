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
