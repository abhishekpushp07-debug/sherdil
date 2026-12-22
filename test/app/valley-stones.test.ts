import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import test from 'node:test';
import { MeshStandardMaterial } from 'three';
import { scatter } from '../../src/render/valley/land-floor.ts';

test('valley stones: soften the light without moving the scatter silhouettes', () => {
  const layouts = [
    [28, 36, '93e7ddb6faf50aa9f12546a1ee5d982bd223038dac4b9abd5a8632e601cfbd3c'],
    [70, 90, '1c05a4b489f432c904a75fa2b9cd138c73da9cf1096f13b077a55bcc7d1174eb'],
  ] as const;
  for (const [width, depth, original] of layouts) {
    const { geometry, material } = scatter(width, depth);
    assert.ok(material instanceof MeshStandardMaterial);
    assert.equal(material.flatShading, false);
    assert.equal(material.map, null);
    const hash = createHash('sha256');
    for (const { array } of [geometry.getAttribute('position'), geometry.index!]) {
      hash.update(Buffer.from(array.buffer, array.byteOffset, array.byteLength));
    }
    assert.equal(hash.digest('hex'), original);
    assert.equal(geometry.getAttribute('normal').count, geometry.getAttribute('position').count);
    geometry.dispose();
    material.dispose();
  }
});

test('valley stones: weathering varies over an exposed cap and leaves the foot dark', () => {
  const { geometry, material } = scatter(28, 36);
  assert.ok(material instanceof MeshStandardMaterial);
  const color = geometry.getAttribute('color');
  const crown = [1, 3, 5, 7, 9].map(i => color.getY(i));
  assert.ok(Math.max(...crown) - Math.min(...crown) > .045);
  for (const i of [0, 2, 4, 6, 8]) {
    assert.ok(color.getY(i) < Math.min(...crown));
  }
  geometry.dispose();
  material.dispose();
});

test('valley stones: mineral detail is limited to pebbles in the shared mesh', () => {
  const { geometry, material } = scatter(28, 36);
  assert.ok(material instanceof MeshStandardMaterial);
  const mask = geometry.getAttribute('pebble');
  assert.ok(mask?.array instanceof Uint8Array);
  assert.equal(mask.count, geometry.getAttribute('position').count);
  assert.ok(mask.array.includes(0) && mask.array.includes(1));
  const index = geometry.index!;
  for (let i = 0; i < index.count; i += 3) {
    const value = mask.getX(index.getX(i));
    assert.equal(mask.getX(index.getX(i + 1)), value);
    assert.equal(mask.getX(index.getX(i + 2)), value);
  }
  assert.equal(material.map, null);
  geometry.dispose();
  material.dispose();
});
