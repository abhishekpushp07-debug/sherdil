import assert from 'node:assert/strict';
import { test } from 'node:test';
import { BufferAttribute, Vector3 } from 'three';
import { MISSIONS, missionById } from '../../src/core/data/missions.ts';
import { soaringBird } from '../../src/render/valley/soaring.ts';
import { approachCamera, approachSeconds } from '../../src/render/valley/survey.ts';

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

test('brief vulture: the full wingspan clears the cedar tips, helmet and screen edges throughout the camera arc', () => {
  // Both tracks are translated by the same mission start, so one pass
  // covers the angular clearances in all daylight shots.
  const m = missionById(1), { mesh,update } = soaringBird(m)!;
  const { camera,at } = approachCamera(m);
  const points = mesh.geometry.getAttribute('position'), v = new Vector3();
  for (let i=0;i<=126;i++) {
    const t = approachSeconds*i/126;
    at(t);
    update(t);
    mesh.updateMatrixWorld();
    let left = 640, right = 0;
    for (let j=0;j<points.count;j++) {
      v.fromBufferAttribute(points,j).applyMatrix4(mesh.matrixWorld).project(camera);
      const x = 320*(1+v.x), y = 280*(1-v.y);
      assert.ok(x>160 && x<425 && y>19 && y<72 && v.z<1);
      if (i===0) assert.ok(y<43);
      left = Math.min(left,x);
      right = Math.max(right,x);
    }
    assert.ok(right-left>24 && right-left<74);
  }
});

test('brief vulture: asymmetric flex keeps the shoulders set and reduced motion holds without new uploads', () => {
  const {mesh,update} = soaringBird(missionById(1))!;
  const points = mesh.geometry.getAttribute('position');
  assert.ok(points instanceof BufferAttribute);
  const rest = points.array.slice();
  let left = 0, right = 0;
  for (let i=0;i<points.count;i++) {
    if (points.getX(i)<points.getX(left)) left = i;
    if (points.getX(i)>points.getX(right)) right = i;
  }
  update(1.6);
  const dl = points.getY(left)-rest[left*3+1]!, dr = points.getY(right)-rest[right*3+1]!;
  assert.ok(Math.abs(dl-dr)>.01 && Math.abs(dl)<.12 && Math.abs(dr)<.12);
  for (let i=0;i<points.count;i++) {
    if (Math.abs(points.getX(i))<.5 && points.getZ(i)>-.3)
      assert.equal(points.getY(i),rest[i*3+1]);
  }
  update(approachSeconds);
  const held = points.array.slice(), version = points.version;
  update(approachSeconds);
  update(60);
  assert.equal(points.version,version);
  update(-1);
  assert.deepEqual(points.array,rest);
  update(approachSeconds);
  assert.deepEqual(points.array,held);
});
