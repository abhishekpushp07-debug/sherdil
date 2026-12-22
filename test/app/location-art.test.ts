import assert from 'node:assert/strict';
import test from 'node:test';
import { readFileSync } from 'node:fs';
import { locationFrame } from '../../src/render/missions.ts';

test('locations: twenty distinct crops fit the embedded WebP without touching another scene', () => {
  const data = readFileSync('art/valley/missions.webp');
  assert.equal(data.toString('ascii', 12, 16), 'VP8 ');
  const width = data.readUInt16LE(26) & 0x3fff;
  const height = data.readUInt16LE(28) & 0x3fff;
  assert.equal(width, 1586);
  assert.equal(height, 992);
  const frames = Array.from({ length: 20 }, (_, i) => locationFrame(i + 1)!);
  for (const [i, f] of frames.entries()) {
    assert.ok(f.x > 0 && f.y > 0 && f.w > 380 && f.h > 170);
    assert.ok(f.x + f.w < width && f.y + f.h < height);
    for (const g of frames.slice(i + 1)) {
      assert.ok(f.x + f.w < g.x || f.y + f.h < g.y);
    }
  }
  for (const id of [0, 21, 1.5, NaN]) assert.equal(locationFrame(id), null);
});
