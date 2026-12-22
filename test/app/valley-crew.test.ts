import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Vector3 } from 'three';
import { addArtilleryCrew } from '../../src/render/valley/artillery-crew.ts';
import type { Parts } from '../../src/render/valley/object-geometry.ts';

test('artillery crew: goggles cover both faces and no triangle collapses at a tailoring pole', () => {
  const pieces: Parts = [];
  addArtilleryCrew(pieces);
  const goggles = new Set<number>();
  const a = new Vector3(), b = new Vector3(), c = new Vector3();
  for (const part of pieces) {
    const position = part.getAttribute('position'), color = part.getAttribute('color');
    for (let i = 0; i < position.count; i += 3) {
      a.fromBufferAttribute(position, i);
      b.fromBufferAttribute(position, i + 1);
      c.fromBufferAttribute(position, i + 2);
      if (a.y > .93 && a.y < 1.04 && color.getZ(i) > color.getX(i)*1.3) goggles.add(Math.sign(a.x));
      assert.ok(a.sub(c).cross(b.sub(c)).length() > 1e-8);
    }
    part.dispose();
  }
  assert.deepEqual(goggles, new Set([-1,1]));
});

test('artillery crew: four flat boot soles meet the snow without sinking', () => {
  const pieces: Parts = [];
  addArtilleryCrew(pieces);
  let soles = 0;
  for (const part of pieces) {
    const points = part.getAttribute('position');
    let contact = 0;
    for (let i = 0; i < points.count; i++) {
      assert.ok(points.getY(i) > -.01);
      if (Math.abs(points.getY(i)) < 1e-6) contact++;
    }
    if (contact >= 12) soles++;
    part.dispose();
  }
  assert.equal(soles, 4);
});
