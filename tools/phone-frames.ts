import { readFileSync } from 'node:fs';

const MINUTE_US = 60_000_000;
const MINUTES = 60;
const DURATION_US = MINUTES * MINUTE_US;
const TARGET_FRAMES_PER_MINUTE = 1800;
const STALL_US = 100_000;

type Stall = { fromUs: number; toUs: number; gapMs: number };

export function analysePhoneFrames(trace: unknown) {
  if (!trace || typeof trace !== 'object' || Array.isArray(trace)
    || !('durationUs' in trace) || trace.durationUs !== DURATION_US) {
    throw new Error('durationUs must be 3600000000 for one uninterrupted hour');
  }
  if (!('presentedUs' in trace) || !Array.isArray(trace.presentedUs) || trace.presentedUs.length === 0) {
    throw new Error('presentedUs must be a nonempty array of game presentation timestamps');
  }

  const minuteFrames = Array<number>(MINUTES).fill(0);
  const gapsUs: number[] = [];
  const stalls: Stall[] = [];
  function addGap(fromUs: number, toUs: number) {
    const gapUs = toUs - fromUs;
    if (gapUs > 0) gapsUs.push(gapUs);
    if (gapUs > STALL_US) stalls.push({ fromUs, toUs, gapMs: gapUs / 1000 });
  }

  let previousUs = -1;
  for (let index = 0; index < trace.presentedUs.length; index++) {
    const us: unknown = trace.presentedUs[index];
    if (typeof us !== 'number' || !Number.isSafeInteger(us)
      || us < 0 || us >= DURATION_US || us <= previousUs) {
      throw new Error(`presentedUs[${index}] must be an increasing integer in [0, ${DURATION_US})`);
    }
    const minute = Math.floor(us / MINUTE_US);
    minuteFrames[minute] = minuteFrames[minute]! + 1;
    addGap(Math.max(0, previousUs), us);
    previousUs = us;
  }
  addGap(previousUs, DURATION_US);
  gapsUs.sort((a, b) => a - b);

  const belowTargetMinutes = minuteFrames.flatMap((frames, index) =>
    frames < TARGET_FRAMES_PER_MINUTE ? [index + 1] : []);
  const manualReview = stalls.length > 0;
  const verdict = belowTargetMinutes.length > 0 ? 'timing-fail'
    : manualReview ? 'manual-review' : 'timing-pass';
  const fpsOverTenMinutes = (counts: number[]) => counts.reduce((sum, count) => sum + count, 0) / 600;
  const percentileMs = (rank: number) => gapsUs[Math.ceil(gapsUs.length * rank) - 1]! / 1000;

  return {
    scope: 'Frame timing only. Physical device, price, controls and player experience require separate evidence.',
    verdict,
    manualReview,
    durationUs: DURATION_US,
    presentedFrames: trace.presentedUs.length,
    averageFps: trace.presentedUs.length / 3600,
    first10MinFps: fpsOverTenMinutes(minuteFrames.slice(0, 10)),
    last10MinFps: fpsOverTenMinutes(minuteFrames.slice(-10)),
    minuteFrames,
    belowTargetMinutes,
    gapsMs: { p95: percentileMs(0.95), p99: percentileMs(0.99), max: percentileMs(1) },
    stalls,
  };
}

if (import.meta.main) {
  try {
    const [path] = process.argv.slice(2);
    if (!path || process.argv.length !== 3) throw new Error('Usage: node tools/phone-frames.ts <trace.json>');
    const report = analysePhoneFrames(JSON.parse(readFileSync(path, 'utf8')));
    console.log(JSON.stringify(report, null, 2));
    if (report.verdict !== 'timing-pass') process.exitCode = 1;
  } catch (error) {
    console.error(error instanceof Error ? error.message : error);
    process.exitCode = 2;
  }
}
