import assert from 'node:assert/strict';
import { spawnSync } from 'node:child_process';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';
import { findAssets, isAsset } from '../../tools/no-assets.ts';

test('no-assets: flags binary file names', (t) => {
  for (const path of ['snow.PNG', 'ridge.jpg', 'map.JPEG', 'valley.WebP', 'steps.ogg', 'wind.wav', 'song.mp3', 'face.TTF', 'body.woff2']) {
    assert.equal(isAsset(path), true, path);
  }
  for (const path of ['game.ts', 'icon.svg', 'terrain.png.ts', 'folder.png/source']) {
    assert.equal(isAsset(path), false, path);
  }

  const folder = mkdtempSync(join(tmpdir(), 'sherdil-assets-'));
  t.after(() => rmSync(folder, { recursive: true, force: true }));
  const nested = join(folder, 'nested');
  mkdirSync(nested);
  const picture = join(folder, 'scene.webp');
  const sound = join(nested, 'wind.WAV');
  writeFileSync(picture, '');
  writeFileSync(sound, '');
  writeFileSync(join(nested, 'source.ts'), '');
  assert.deepEqual(findAssets([folder]), [sound, picture]);
});

test('no-assets: command fails on a planted file', (t) => {
  const folder = mkdtempSync(join(tmpdir(), 'sherdil-assets-cli-'));
  t.after(() => rmSync(folder, { recursive: true, force: true }));
  const art = join(folder, 'art');
  mkdirSync(art);
  writeFileSync(join(art, 'dawn.webp'), '');
  writeFileSync(join(art, 'wind.mp3'), '');

  const script = fileURLToPath(new URL('../../tools/no-assets.ts', import.meta.url));
  const planted = spawnSync(process.execPath, [script, 'art'], { cwd: folder, encoding: 'utf8' });
  assert.equal(planted.status, 1, planted.stdout + planted.stderr);
  assert.deepEqual(planted.stdout.trim().split(/\r?\n/), [join('art', 'dawn.webp'), join('art', 'wind.mp3')]);

  const cwd = fileURLToPath(new URL('../..', import.meta.url));
  const clean = spawnSync(process.execPath, [script], { cwd, encoding: 'utf8' });
  assert.equal(clean.status, 0, clean.stdout + clean.stderr);
  assert.equal(clean.stdout.trim(), 'No assets found.');
});
