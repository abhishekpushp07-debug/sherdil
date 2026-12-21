import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import test from 'node:test';
import { filesFor } from '../../tools/one.ts';

function runOne(name: string) {
  const env = { ...process.env };
  delete env.NODE_TEST_CONTEXT;
  return spawnSync(process.execPath, ['tools/one.ts', name], { encoding: 'utf8', env });
}

test('one: finds only files holding the name', () => {
  const name = ['rng:', 'same seed'].join(' ');
  assert.deepEqual(filesFor(name), ['test/core.test.ts']);
  const found = runOne(name);
  assert.equal(found.status, 0, found.stdout + found.stderr);
  assert.match(found.stdout, /^# pass 1$/m);
  assert.match(found.stdout, /^# fail 0$/m);

  // A textual match in this source file must not count as a passing test.
  const unknown = 'one: deliberately absent case';
  assert.deepEqual(filesFor(unknown), ['test/app/one.test.ts']);
  const missing = runOne(unknown);
  assert.equal(missing.status, 1);
  assert.match(missing.stdout, /^# pass 0$/m);
  assert.match(missing.stderr, /No test name matches/);
});
