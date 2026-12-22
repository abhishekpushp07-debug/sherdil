import assert from 'node:assert/strict';
import { test } from 'node:test';
import { snowLine, summitLand } from '../../src/render/valley/summit-land.ts';

test('summit edge: the trail ends beyond the boots and descends behind the mast', () => {
  const ground = summitLand();
  const p = ground.geometry.getAttribute('position');
  let far = 0, trail = 0;
  for (let i = 0; i < p.count; i++) {
    const x = p.getX(i), y = p.getY(i), z = p.getZ(i);
    if (Math.abs(x + .46) > .28) continue;
    if (z < -2.5) {
      assert.ok(y < -.8);
      far++;
    }
    if (z >= -.2 && z <= 4.2) {
      assert.ok(Math.abs(y - snowLine(z)) < .009);
      trail++;
    }
  }
  assert.ok(far > 20 && trail > 200);
  ground.geometry.dispose();
  ground.material.map!.dispose();
  ground.material.dispose();
});
