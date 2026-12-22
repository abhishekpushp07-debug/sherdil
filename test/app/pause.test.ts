import { watchBack } from '../../src/platform/page.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { countdownNumber, pauseStep, tickCountdown, worldRuns, type PauseState } from '../../src/app/pause.ts';

test('pause: only running lets the world move', () => {
  assert.equal(worldRuns({ kind: 'running' }), true);
  assert.equal(worldRuns({ kind: 'paused' }), false);
  assert.equal(worldRuns({ kind: 'confirm' }), false);
  assert.equal(worldRuns({ kind: 'countdown', seconds: 3 }), false);
});

test('pause: button opens and resume counts down', () => {
  const running: PauseState = { kind: 'running' };
  const paused = pauseStep(running, 'open');
  assert.deepEqual(paused, { kind: 'paused' });

  const countdown = pauseStep(paused, 'resume');
  assert.deepEqual(countdown, { kind: 'countdown', seconds: 3 });
  assert.deepEqual(pauseStep(countdown, 'open'), paused);

  const confirm = pauseStep(paused, 'restart');
  assert.deepEqual(confirm, { kind: 'confirm' });
  assert.deepEqual(pauseStep(confirm, 'yes'), running);
  assert.deepEqual(pauseStep(confirm, 'no'), paused);

  assert.equal(pauseStep(running, 'restart'), running);
  assert.equal(pauseStep(countdown, 'resume'), countdown);
  assert.equal(pauseStep(confirm, 'open'), confirm);
});

test('pause: countdown shows 3 2 1 then runs', () => {
  let state = pauseStep({ kind: 'paused' }, 'resume');
  assert.equal(countdownNumber(state), 3);
  assert.equal(tickCountdown(state, -1), state);
  assert.equal(tickCountdown(state, NaN), state);

  state = tickCountdown(state, 0.99);
  assert.equal(countdownNumber(state), 3);
  state = tickCountdown(state, 0.01);
  assert.equal(countdownNumber(state), 2);
  state = tickCountdown(state, 0.37);
  assert.equal(countdownNumber(state), 2);
  state = tickCountdown(state, 0.63);
  assert.equal(countdownNumber(state), 1);
  state = tickCountdown(state, 0.19);
  assert.equal(countdownNumber(state), 1);
  state = tickCountdown(state, 0.81);
  assert.equal(countdownNumber(state), null);
  assert.equal(worldRuns(state), true);
  assert.equal(tickCountdown(state, 99), state);
});

test('pause: back key opens then resumes and dismisses confirmation', () => {
  const first = pauseStep({ kind: 'running' }, 'back');
  assert.deepEqual(first, { kind: 'paused' });
  const second = pauseStep(first, 'back');
  assert.deepEqual(second, { kind: 'countdown', seconds: 3 });
  assert.deepEqual(pauseStep(second, 'back'), first);
  assert.deepEqual(pauseStep({ kind: 'confirm' }, 'back'), first);
});

test('pause: auto-repeat and browser shortcuts cannot dismiss the panel', () => {
  const target = new EventTarget();
  let count = 0;
  watchBack(target, () => count++);
  for (const extras of [{}, { repeat: true }, { altKey: true }, { ctrlKey: true }, { metaKey: true }]) {
    target.dispatchEvent(Object.assign(new Event('keydown'), { key: 'Escape', ...extras }));
  }
  assert.equal(count, 1);
});

test('pause: hidden app opens the panel even mid-countdown', () => {
  for (const state of [{ kind: 'running' }, { kind: 'countdown', seconds: 0.2 }] as const) {
    const first = pauseStep(state, 'open');
    assert.deepEqual(first, { kind: 'paused' });
    assert.equal(pauseStep(first, 'open'), first);
  }
});
