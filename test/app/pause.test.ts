import assert from 'node:assert/strict';
import { test } from 'node:test';
import { pauseStep, worldRuns, type PauseState } from '../../src/app/pause.ts';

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
