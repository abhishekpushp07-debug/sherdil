import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

test('tsconfig: every documented strict flag is on', () => {
  const decisions = readFileSync(new URL('../../docs/DECISIONS.md', import.meta.url), 'utf8');
  const section = decisions.split(/^##[ \t]+/m).find((part) => /^Strict flags[ \t]*(?:\r?\n|$)/.test(part));
  assert.ok(section, 'Missing Strict flags section in docs/DECISIONS.md');
  const flags = new Set(section.match(/`[A-Za-z]\w*`/g)?.map((flag) => flag.slice(1, -1)));
  assert.ok(flags.size >= 7, 'Document at least seven distinct strict flags');

  const raw = readFileSync(new URL('../../tsconfig.json', import.meta.url), 'utf8');
  const config = JSON.parse(raw) as { compilerOptions?: Record<string, unknown> };
  for (const flag of flags) assert.equal(config.compilerOptions?.[flag], true, `Keep ${flag} enabled`);
});
