import { buildSync } from 'esbuild';
import { strict as assert } from 'node:assert';
import { once } from 'node:events';
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { discoverPage, withChrome } from '../../tools/chrome.ts';
import { capture } from '../../tools/see.ts';

test('capture: waits for a page within the startup deadline', { timeout: 15_000 }, async t => {
  const page = 'ws://127.0.0.1/devtools/page/1';
  const replies = [
    [],
    [{ type: 'service_worker', webSocketDebuggerUrl: 'ws://127.0.0.1/worker' }],
    [{ type: 'page', webSocketDebuggerUrl: page }],
  ];
  let requests = 0, status = 200;
  const server = createServer((req, res) => {
    if (req.url !== '/json/list') res.writeHead(404).end();
    else res.writeHead(status).end(JSON.stringify(replies[requests++] ?? []));
  });
  t.after(() => { server.close(); });
  server.listen(0, '127.0.0.1');
  await once(server, 'listening');
  const address = server.address();
  assert.ok(address && typeof address !== 'string');
  const origin = `http://127.0.0.1:${address.port}`;
  assert.equal(await discoverPage(origin), page);
  assert.equal(requests, 3);
  await assert.rejects(discoverPage(origin, 100), /Chrome did not open a page/);
  status = 503;
  await assert.rejects(discoverPage(origin), /503/);
});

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

test('capture: page draws the card scene', async t => {
  const dir = mkdtempSync(join(tmpdir(), 'sherdil-card-'));
  t.after(() => rmSync(dir, { recursive: true, force: true }));
  const page = join(dir, 'index.html');
  const bundle = buildSync({
    entryPoints: ['src/web/capture.ts'], bundle: true, loader: { '.webp': 'dataurl' }, write: false,
  }).outputFiles[0]!;
  writeFileSync(page, `<!doctype html><body><script>${bundle.text}</script>`);
  await withChrome(page, { width: 1280, height: 720 }, async chrome => {
    await assert.rejects(chrome.evaluate('capture.open("missing", 1999)'), /missing.*card/);
    await chrome.evaluate('capture.open("card", 1999)');
    assert.deepEqual(await chrome.evaluate('capture.frame(90)'), { seed: 1999, tick: 90 });
    const pixels = await chrome.evaluate(`[200,400,600].map(x =>
      [...document.querySelector('canvas').getContext('2d').getImageData(x,300,1,1).data])`);
    assert.deepEqual(pixels, [[255, 0, 0, 255], [0, 255, 0, 255], [0, 0, 255, 255]]);
  });
});

test('capture: same seed and tick give same picture', async () => {
  const options = { seed: 1999, tick: 30, size: { width: 1280, height: 720 } };
  const first = await capture('card', options);
  const second = await capture('card', options);
  const next = await capture('card', { ...options, tick: 31 });
  assert.ok(first.equals(second), 'Tick 30 changed between captures');
  assert.ok(!first.equals(next), 'Tick 31 did not change the picture');
});
