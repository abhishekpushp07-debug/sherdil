import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { test } from 'node:test';

test('testone: app tests are found', () => {
  const env = { ...process.env };
  delete env.NODE_TEST_CONTEXT;
  const run = spawnSync(process.execPath, ['tools/one.ts', 'strings: every key'], { encoding: 'utf8', env });

  assert.equal(run.status, 0, run.stderr);
  assert.match(run.stdout, /^ok 1 - strings: every key has three non-empty entries$/m);
  assert.match(run.stdout, /^# pass 1$/m);
  assert.match(run.stdout, /^# fail 0$/m);
});
