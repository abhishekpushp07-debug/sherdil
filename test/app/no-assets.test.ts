import assert from 'node:assert/strict';
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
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
