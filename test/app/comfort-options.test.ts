import assert from 'node:assert/strict';
import { test } from 'node:test';
import { press, release, startStory, tick as tickStory } from '../../src/app/story.ts';
import { heartbeat } from '../../src/audio/sfx.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { fxNew, fxStep, hurtAlpha } from '../../src/render/fx.ts';
import { skipProgress, skipSeconds } from '../../src/render/comfort.ts';

test('comfort: hurt edge does not strobe', () => {
  const fx = fxNew();
  const starts: number[] = [];
  const beats: number[] = [];
  for (let tick = 1; tick <= 90; tick++) {
    fxStep(fx, [{ type: 'hurt', amount: 1 }]);
    if (hurtAlpha(fx.hurt) === 0.55) starts.push(tick);
    if (heartbeat(true, tick)) beats.push(tick);
  }

  assert.equal(starts[0], 1);
  assert.ok(starts.length > 1);
  assert.ok(starts.slice(1).every((start, index) => (start - starts[index]!) * DT >= 0.34));
  assert.deepEqual(beats, [30, 60, 90]);
  const isolated = fxNew();
  fxStep(isolated, [{ type: 'hurt', amount: 1 }]);
  assert.equal(isolated.hurt, 0.35);
  for (let tick = 0; tick < 11; tick++) fxStep(isolated, []);
  assert.equal(isolated.hurt, 0);
});

test('comfort: skip times are 0.5, 1 and 2 seconds', () => {
  for (const [choice, seconds] of [['short', 0.5], ['normal', 1], ['long', 2]] as const) {
    assert.equal(skipSeconds(choice), seconds);
    assert.equal(skipProgress(0, choice), 0);
    assert.equal(skipProgress(seconds / 2, choice), 0.5);
    assert.equal(skipProgress(seconds, choice), 1);
    assert.equal(skipProgress(seconds * 2, choice), 1);
  }
  assert.equal(skipProgress(-0.5, 'short'), 0);
  assert.equal(skipProgress(NaN, 'normal'), 0);
});

test('comfort: a long choice needs two seconds to skip', () => {
  const heldAt = 500;
  const held = press(startStory('intro'), heldAt);
  const holdMs = skipSeconds('long') * 1000;
  assert.equal(tickStory(held, heldAt + 1999, holdMs), null);
  const early = release(held, heldAt + 1999, holdMs);
  assert.equal(early.kind, 'card');
  if (early.kind === 'card') assert.equal(early.index, 1);
  assert.equal(tickStory(held, heldAt + 2000, holdMs)?.kind, 'done');
  assert.equal(release(held, heldAt + 2000, holdMs).kind, 'done');
  assert.equal(tickStory(held, heldAt + 1000)?.kind, 'done');
});
