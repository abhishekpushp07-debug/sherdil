import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';

test('commands: every npm script is listed', () => {
  const manifest = JSON.parse(readFileSync('package.json', 'utf8')) as { scripts: Record<string, string> };
  const rows = readFileSync('docs/COMMANDS.md', 'utf8').split(/\r?\n/);
  const entries = new Set(rows.filter(line => line.startsWith('|')).map(line => line.split('|')[1]?.trim()));
  for (const name of Object.keys(manifest.scripts)) {
    assert.ok(entries.has('`' + name + '`'), 'Missing script in docs/COMMANDS.md: ' + name);
  }
});
