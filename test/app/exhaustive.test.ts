import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';

function body(file: string, name: string): string {
  const source = readFileSync(new URL(`../../src/core/${file}.ts`, import.meta.url), 'utf8');
  const start = source.indexOf(`function ${name}(`);
  assert.notEqual(start, -1);
  return source.slice(start, source.indexOf('\n}', start));
}

test('exhaustive: fire', () => {
  assert.match(body('combat', 'fire'), /^\s*default:\s*return assertNever\(def\.pattern\);/m);
});

test('exhaustive: updateEnemies', () => {
  assert.match(body('foes', 'updateEnemies'), /^\s*default:\s*return assertNever\(a\);/m);
});

test('exhaustive: updateGoal', () => {
  assert.match(body('goals', 'updateGoal'), /^\s*default:\s*return assertNever\(o\);/m);
});

test('exhaustive: applyChoice', () => {
  assert.match(body('levelup', 'applyChoice'), /^\s*default:\s*return assertNever\(c\);/m);
});
