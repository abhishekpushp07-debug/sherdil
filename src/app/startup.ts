export function startupMs(start: number, firstFrame: number): number {
  const elapsed = firstFrame - start;
  return Number.isFinite(elapsed) ? Math.max(0, Math.round(elapsed)) : 0;
}

export function startupText(start: number, firstFrame: number): string {
  return `cold start: ${startupMs(start, firstFrame)} ms`;
}
