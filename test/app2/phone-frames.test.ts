import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { fileURLToPath } from 'node:url';

const durationUs = 3_600_000_000;

function frames(fps: number, seconds: number, startUs = 0): number[] {
  return Array.from({ length: fps * seconds }, (_, index) =>
    startUs + Math.floor(index * 1_000_000 / fps));
}

test('phone frames: screens an hour of presentation timing', async (t) => {
  const { analysePhoneFrames } = await import('../../tools/phone-frames.ts');
  const steady = { durationUs, presentedUs: frames(30, 3600) };
  const good = analysePhoneFrames(steady);
  assert.equal(good.verdict, 'timing-pass');
  assert.equal(good.manualReview, false);
  assert.equal(good.presentedFrames, 108_000);
  assert.deepEqual(good.minuteFrames, Array(60).fill(1800));
  assert.deepEqual(good.belowTargetMinutes, []);
  assert.deepEqual([good.averageFps, good.first10MinFps, good.last10MinFps], [30, 30, 30]);
  assert.deepEqual(good.gapsMs, { p95: 33.334, p99: 33.334, max: 33.334 });
  assert.deepEqual(good.stalls, []);

  const throttled = analysePhoneFrames({
    durationUs,
    presentedUs: [...frames(32, 3000), ...frames(22, 600, 3_000_000_000)],
  });
  assert.equal(throttled.averageFps, 109_200 / 3600);
  assert.equal(throttled.first10MinFps, 32);
  assert.equal(throttled.last10MinFps, 22);
  assert.deepEqual(throttled.minuteFrames, [...Array(50).fill(1920), ...Array(10).fill(1320)]);
  assert.deepEqual(throttled.belowTargetMinutes, [51, 52, 53, 54, 55, 56, 57, 58, 59, 60]);
  assert.equal(throttled.verdict, 'timing-fail');
  assert.equal(throttled.manualReview, false);

  const hiccups = {
    durationUs,
    presentedUs: frames(40, 3600).filter((us) =>
      us >= 125_000 && us <= durationUs - 150_000
      && !(us > 123_000_000 && us < 123_150_000)
      && !(us > 200_000_000 && us < 200_100_000)),
  };
  const review = analysePhoneFrames(hiccups);
  assert.deepEqual(review.belowTargetMinutes, []);
  assert.equal(review.verdict, 'manual-review');
  assert.equal(review.manualReview, true);
  assert.deepEqual(review.gapsMs, { p95: 25, p99: 25, max: 150 });
  assert.deepEqual(review.stalls, [
    { fromUs: 0, toUs: 125_000, gapMs: 125 },
    { fromUs: 123_000_000, toUs: 123_150_000, gapMs: 150 },
    { fromUs: durationUs - 150_000, toUs: durationUs, gapMs: 150 },
  ]);

  for (const trace of [
    null, [], {}, { presentedUs: [0] }, { durationUs: durationUs - 1, presentedUs: [0] },
    { durationUs, presentedUs: '0' }, { durationUs, presentedUs: [] },
  ]) {
    assert.throws(() => analysePhoneFrames(trace));
  }
  for (const presentedUs of [
    [-1], [0, 2.5], [0, 0], [3, 2], [durationUs], [durationUs + 1], [NaN], [Infinity], ['0'],
  ]) {
    assert.throws(() => analysePhoneFrames({ durationUs, presentedUs }), /presentedUs\[/);
  }
  const truncated = analysePhoneFrames({ durationUs, presentedUs: steady.presentedUs.slice(0, -1800) });
  assert.equal(truncated.verdict, 'timing-fail');
  assert.equal(truncated.manualReview, true);
  assert.deepEqual(truncated.belowTargetMinutes, [60]);
  assert.equal(truncated.stalls.at(-1)?.toUs, durationUs);
  assert.ok(truncated.gapsMs.max > 60_000);

  const dir = mkdtempSync(join(tmpdir(), 'phone-frames-'));
  t.after(() => rmSync(dir, { recursive: true, force: true }));
  const script = fileURLToPath(new URL('../../tools/phone-frames.ts', import.meta.url));
  const tracePath = join(dir, 'trace.json');
  for (const [trace, expected] of [[steady, good], [hiccups, review]] as const) {
    writeFileSync(tracePath, JSON.stringify(trace));
    const result = spawnSync(process.execPath, [script, tracePath], { encoding: 'utf8' });
    assert.equal(result.status, expected.manualReview ? 1 : 0, result.stderr);
    assert.deepEqual(JSON.parse(result.stdout), expected);
  }
  writeFileSync(tracePath, '{');
  for (const args of [[tracePath], []]) {
    const invalid = spawnSync(process.execPath, [script, ...args], { encoding: 'utf8' });
    assert.equal(invalid.status, 2, invalid.stderr);
    assert.equal(invalid.stdout, '');
    assert.ok(invalid.stderr.length > 0);
  }
});
