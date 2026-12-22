import { strict as assert } from 'node:assert';
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { withChrome } from '../../tools/chrome.ts';

test('capture: chrome reads a page value', async t => {
  const dir = mkdtempSync(join(tmpdir(), 'sherdil-page-'));
  t.after(() => rmSync(dir, { recursive: true, force: true }));
  const page = join(dir, 'index.html');
  writeFileSync(page, '<canvas id="game" width="200" height="100"></canvas>');
  await withChrome(page, { width: 200, height: 100 }, async chrome => {
    assert.deepEqual(await chrome.evaluate('Promise.resolve([game.width, game.getContext("webgl2") !== null])'), [200, true]);
    const png = await chrome.screenshot();
    assert.equal(png.subarray(0, 8).toString('hex'), '89504e470d0a1a0a');
    assert.deepEqual([png.readUInt32BE(16), png.readUInt32BE(20)], [200, 100]);
  });
});
