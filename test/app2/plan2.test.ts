import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';

test('plan2: PLAN2 closes plan 1', () => {
  const text = readFileSync('docs/v2/PLAN2.md', 'utf8');
  assert.ok(text.includes('P052 to P100 are superseded'));
  const phases = [...text.matchAll(/^\| (S\d{3}) \|/gm)].map(m => m[1]);
  assert.deepEqual(phases, Array.from({length: 100}, (_, i) => 'S' + String(i + 1).padStart(3, '0')));
  const section = text.split(/^## Takeover\s*$/m)[1]?.split(/^## /m)[0];
  assert.ok(section);
  for (const phrase of ['specs/S001', 'specs/S100', 'only active plan', 'tools/next-pocket.ts']) {
    assert.ok(section.includes(phrase), phrase);
  }
});
