import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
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

test('plan2: README indexes every design file', () => {
  const readme = readFileSync('docs/v2/README.md', 'utf8');
  const table = readme.split(/\r?\n\r?\n/).find(block => /^\| File \| What \|\r?$/m.test(block));
  assert.ok(table, 'README is missing the design index table');
  const indexed = [...table.matchAll(/^\|([^|\r\n]+)\|[^|\r\n]+\|[ \t]*\r?$/gm)]
    .flatMap(row => row[1]!.split(','))
    .map(entry => entry.trim().replace(/^`(.+)`$/, '$1'));
  const docPatterns = indexed.flatMap(entry => {
    const stem = /^([\w-]+\*?)\.md$/.exec(entry)?.[1];
    if (!stem) return [];
    const pattern = stem.replace(/-NN$/, '-[0-9]{2}').replace(/\*$/, '[^/]*');
    return [new RegExp('^' + pattern + '\\.md$')];
  });
  const missingDocs = readdirSync('docs/v2')
    .filter(file => file.endsWith('.md') && !docPatterns.some(pattern => pattern.test(file)))
    .map(file => 'docs/v2/' + file);
  const tables = readdirSync('design2').filter(file => file.endsWith('.json'));
  assert.ok(tables.length, 'No JSON tables found in design2/');
  const missingTables = tables
    .map(file => 'design2/' + file)
    .filter(path => !indexed.includes(path));
  assert.deepEqual([...missingDocs, ...missingTables].sort(), [], 'Files missing from the design index');
});

test('plan2: AGENTS names modes and checks', () => {
  const agents = readFileSync('AGENTS.md', 'utf8');
  const labels = [...agents.matchAll(/^\| `([^\s`]+)/gm)].map(match => match[1]);
  for (const label of ['MAX', 'STD', 'YOU', 'SEE:', 'WATCH:', 'HEAR:']) {
    assert.ok(labels.includes(label), `Missing AGENTS.md label ${label}`);
  }
  for (const path of ['specs/S001', 'src/core2']) {
    assert.ok(agents.includes('`' + path + '`'), `Missing AGENTS.md path ${path}`);
  }

  const commands = agents.split(/^## Commands\s*$/m)[1]?.split(/^## /m)[0];
  assert.ok(commands, 'Missing AGENTS.md commands');
  const scripts: Record<string, unknown> = JSON.parse(readFileSync('package.json', 'utf8')).scripts;
  for (const command of [
    'typecheck', 'test:one -- "<name>"', 'build', 'gate', 'validate2', 'score',
    'see -- <scene>', 'watch -- <scenario> <seconds>', 'hear -- <cue>',
  ]) {
    assert.ok(commands.includes('`npm run ' + command + '`'), `Missing AGENTS.md command ${command}`);
    const name = command.split(' ')[0]!;
    const script = scripts[name];
    assert.ok(typeof script === 'string' && script.trim(), `Missing package.json script ${name}`);
  }
});
