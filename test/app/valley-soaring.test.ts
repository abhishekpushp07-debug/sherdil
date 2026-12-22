import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Vector3 } from 'three';
import { MISSIONS, missionById } from '../../src/core/data/missions.ts';
import { soaringBird } from '../../src/render/valley/soaring.ts';

test('brief vulture: one adult silhouette with slotted wingtips and a long diamond tail in clear daylight', () => {
  for (const m of MISSIONS) {
    const bird = soaringBird(m);
    if (m.modifiers.blizzard || m.modifiers.night) {
      assert.equal(bird,null);
      continue;
    }
    assert.ok(bird);
    const { mesh } = bird, { geometry, material } = mesh;
    assert.ok(!mesh.castShadow && mesh.children.length===0 && !Array.isArray(material));
    assert.ok(material.fog && material.depthTest && !material.transparent);
    assert.ok(geometry.index && geometry.index.count/3<=120);
    geometry.computeBoundingBox();
    const { min,max } = geometry.boundingBox!;
    assert.ok(max.x-min.x>=2.6 && max.x-min.x<=2.9);
    assert.ok(max.z-min.z>=1.05 && max.z-min.z<=1.25);
    const points = geometry.getAttribute('position');
    for (const side of [-1,1]) {
      const tips = new Set<number>();
      for (let i=0;i<points.count;i++) {
        const x = side*points.getX(i), z = points.getZ(i);
        if (x>1.2) tips.add(z);
        if (z<-.6) assert.ok(Math.abs(x)<.08);
      }
      assert.ok(tips.size>=5);
    }
    geometry.dispose();
    material.dispose();
  }
  assert.ok(soaringBird(missionById(1)));
});

test('brief vulture: a continuous glide banks into its turn and points along the actual air track', () => {
  const {mesh,update} = soaringBird(missionById(1))!;
  const from = mesh.position.clone();
  let yaw = mesh.rotation.y;
  for (let i=1;i<=126;i++) {
    update(i/30);
    const v = new Vector3().subVectors(mesh.position,from).multiplyScalar(30);
    assert.ok(v.length()>9 && v.length()<12 && v.z>9 && Math.abs(v.y)<2);
    assert.ok(new Vector3(0,0,1).applyQuaternion(mesh.quaternion).angleTo(v)<.1);
    assert.ok(mesh.rotation.y<yaw && yaw-mesh.rotation.y<.01);
    assert.ok(mesh.rotation.z>.05 && mesh.rotation.z<.22);
    from.copy(mesh.position);
    yaw = mesh.rotation.y;
  }
});
