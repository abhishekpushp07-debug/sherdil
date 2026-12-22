import assert from 'node:assert/strict';
import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
import { filesFor } from '../../tools/one.ts';

test('plan2: test one finds new folders', t => {
  const root = mkdtempSync(join(tmpdir(), 'sherdil-tests-'));
  t.after(() => rmSync(root, { recursive: true, force: true }));
  for (const folder of ['core2', 'app2', 'app2/extra']) mkdirSync(join(root, 'test', folder), { recursive: true });
  const files = ['test/core2/x.test.ts', 'test/app2/y.test.ts', 'test/app2/extra/view.test.ts', 'test/golden2.test.ts'];
  for (const file of files) writeFileSync(join(root, file), 'sample-only-name');
  writeFileSync(join(root, 'test/app2/other.test.ts'), 'unrelated');
  assert.deepEqual(filesFor('sample-only-name', root).sort(), files.sort());
  assert.deepEqual(filesFor('absent', root), []);
  const { scripts } = JSON.parse(readFileSync('package.json', 'utf8')) as { scripts: { test: string } };
  assert.ok(scripts.test.includes('test/app2/*.test.ts'));
});
