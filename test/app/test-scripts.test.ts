import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

test('test-scripts: npm test covers app and rules', () => {
  const manifest = JSON.parse(readFileSync(new URL('../../package.json', import.meta.url), 'utf8')) as {
    scripts?: { test?: unknown };
  };
  const script = manifest.scripts?.test;
  assert.ok(typeof script === 'string', 'npm test must be defined');
  assert.match(script, /\btest\/core\.test\.ts\b/, 'npm test must include the core suite');
  assert.match(script, /\btest\/rules\//, 'npm test must include the rules suites');
  assert.match(script, /\btest\/app\//, 'npm test must include the app suites');
  assert.doesNotMatch(script, /golden/, 'npm test must leave out golden replays');
});
