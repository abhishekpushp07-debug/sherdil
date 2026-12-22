import assert from 'node:assert/strict';
import { test } from 'node:test';
import { loopFrame, loopNew } from '../../src/app/loop.ts';
import { pauseStep, tickCountdown, type PauseState } from '../../src/app/pause.ts';
import { gateTicks, musicLevel } from '../../src/app/pause-time.ts';

test('pause: world is not stepped with a fake clock', () => {
  let loop = loopNew(), now = 0, worldTick = 0;
  function frame(state: PauseState, elapsedMs: number) {
    now += elapsedMs;
    const next = loopFrame(loop, now);
    loop = next.loop;
    worldTick += gateTicks(next.ticks, state);
    return next.ticks;
  }

  const playing: PauseState = { kind: 'running' };
  frame(playing, 0);
  frame(playing, 100);
  assert.equal(worldTick, 3);

  const paused = pauseStep(playing, 'open');
  for (let i = 0; i < 100; i++) assert.equal(frame(paused, 100), 3);
  assert.equal(worldTick, 3);
  const confirm = pauseStep(paused, 'restart');
  frame(confirm, 100);
  assert.equal(worldTick, 3);
  let countdown = pauseStep(pauseStep(confirm, 'no'), 'resume');
  for (let i = 0; i < 30; i++) {
    frame(countdown, 100);
    countdown = tickCountdown(countdown, .1);
  }
  assert.equal(worldTick, 3);
  assert.equal(countdown.kind, 'running');
  frame(countdown, 34);
  assert.equal(worldTick, 4);
});

test('pause: music ducks', () => {
  const playing: PauseState = { kind: 'running' };
  const paused = pauseStep(playing, 'open');
  const confirm = pauseStep(paused, 'restart');
  const countdown = pauseStep(paused, 'resume');
  assert.equal(musicLevel(playing, true), 1);
  for (const state of [paused, confirm, countdown]) assert.equal(musicLevel(state, true), 0.4);
  for (const state of [playing, paused, confirm, countdown]) assert.equal(musicLevel(state, false), 0);
  assert.equal(musicLevel(tickCountdown(countdown, 3), true), 1);
});
