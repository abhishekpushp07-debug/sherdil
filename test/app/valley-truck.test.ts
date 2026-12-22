import assert from 'node:assert/strict';
import test from 'node:test';
import { makeTruck } from '../../src/render/valley/object-structures.ts';
import { release } from '../../src/render/valley/release.ts';

test('truck: four loaded tyres flatten at the snow and surround inset steel rims', () => {
  const truck = makeTruck(1,2);
  const pos = truck.geometry.getAttribute('position');
  assert.equal(truck.children.length,0);
  assert.ok(pos.count/3 <= 2200);
  for (const side of [-1,1]) for (const center of [-.60,.53]) {
    let front = 0, back = 0, rim = 0, dish = 0;
    for (let i = 0; i < pos.count; i++) {
      const x = side*pos.getX(i)/.96, y = pos.getY(i), z = pos.getZ(i)/.96-center;
      if (x < .34 || x > .55 || Math.abs(z) > .22) continue;
      assert.ok(y >= -.001);
      if (y < .001 && x > .445) {
        front = Math.max(front,z);
        back = Math.max(back,-z);
      }
      const distance = Math.hypot(y-.215,z);
      if (distance > .103 && distance < .119) rim = Math.max(rim,x);
      if (distance > .065 && distance < .092) dish = Math.max(dish,x);
    }
    assert.ok(front > .043 && back > .043);
    assert.ok(rim > .51 && dish > .48 && dish < rim-.01);
  }
  release(truck);
});
