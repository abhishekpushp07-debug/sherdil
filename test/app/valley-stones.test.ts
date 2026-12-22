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
