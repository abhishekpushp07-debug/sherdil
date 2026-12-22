import assert from 'node:assert/strict';
import test from 'node:test';
import {
  DataTexture, InstancedMesh, Matrix4, Mesh, MeshStandardMaterial, PerspectiveCamera, Raycaster,
  RepeatWrapping, Vector3, type Intersection,
} from 'three';
import { floor } from '../../src/render/valley/land-floor.ts';
import { makeLandscape } from '../../src/render/valley/landscape.ts';

test('snow and exposed rock flank the low title camera without closing its skyline', () => {
  const mesh = makeLandscape(28, 36).getObjectByName('Valley ridges');
  assert.ok(mesh instanceof Mesh);
  const position = mesh.geometry.getAttribute('position');
  const color = mesh.geometry.getAttribute('color');
  let left = 0, right = 0, saddle = 0, snow = 0, rock = 0;
  for (let i = 0; i < position.count; i++) {
    const x = position.getX(i), z = position.getZ(i), y = position.getY(i);
    assert.ok(Number.isFinite(x + y + z));
    if (x >= 0 && x <= 28 && z >= 0 && z <= 36) assert.ok(y <= 0);
    if (z >= 0) continue;
    const slope = (y - 1.45) / (8 - z);
    const side = (x - 14) / (8 - z);
    if (Math.abs(side) < .06) saddle = Math.max(slope, saddle);
    if (side < -.18 && side > -.27) left = Math.max(slope, left);
    if (side > .18 && side < .27) right = Math.max(slope, right);
    if (y > 2 && color.getZ(i) > .7) snow++;
    if (y > 2 && color.getZ(i) < .25) rock++;
  }
  assert.ok(left > .1 && right > .1 && saddle < .09);
  assert.ok(snow > 100 && rock > 100);
});

test('the long mission floor stays level and texture coordinates remain anchored during camera travel', () => {
  const land = makeLandscape(23, 700);
  const floor = land.getObjectByName('Valley floor');
  assert.ok(floor instanceof Mesh);
  const pos = floor.geometry.getAttribute('position');
  const uv = floor.geometry.getAttribute('uv');
  const camera = new PerspectiveCamera(60, 9 / 16, .05, 300);
  for (const z of [690, 345, 17]) {
    camera.position.set(11, 8, z);
    camera.lookAt(11, 0, z - 16);
    camera.updateMatrixWorld();
    floor.updateMatrixWorld();
    const hit: Intersection | undefined = new Raycaster(camera.position, camera.getWorldDirection(new Vector3())).intersectObject(floor)[0];
    assert.ok(hit && hit.uv);
    assert.ok(Math.abs(hit.point.y) < .02);
    assert.ok(Math.abs(hit.uv.x - (hit.point.x + .241 * hit.point.z) / 13.4) < .00001);
  }
  assert.equal(pos.count, uv.count);
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), z = pos.getZ(i);
    if (x >= 0 && x <= 23 && z >= 0 && z <= 700) assert.ok(Math.abs(pos.getY(i)) < .02);
  }
});

test('one instanced forest frames both banks while the whole playable lane stays open', () => {
  const width = 23, depth = 700;
  const land = makeLandscape(width, depth);
  const forest = land.getObjectByName('Valley pines');
  assert.ok(forest instanceof InstancedMesh);
  const point = new Vector3(), matrix = new Matrix4();
  const pos = forest.geometry.getAttribute('position');
  let left = 0, right = 0, beyond = 0;
  for (let i = 0; i < forest.count; i++) {
    forest.getMatrixAt(i, matrix);
    point.setFromMatrixPosition(matrix);
    if (point.z < 0) beyond++;
    else if (point.x < 0) left++;
    else if (point.x > width) right++;
    for (let j = 0; j < pos.count; j++) {
      point.fromBufferAttribute(pos, j).applyMatrix4(matrix);
      assert.ok(point.x < 0 || point.x > width || point.z < 0 || point.z > depth);
    }
  }
  assert.ok(left > 10 && right > 10 && beyond > 10);
  let draws = 0;
  land.traverse(node => {
    if (node instanceof Mesh) {
      assert.ok(!Array.isArray(node.material));
      draws++;
    }
  });
  assert.ok(draws <= 4);
});

test('distant spurs overlap from opposite banks while keeping the high pass visible', () => {
  const land = makeLandscape(70, 90);
  const mesh = land.getObjectByName('Valley ridges');
  assert.ok(mesh instanceof Mesh);
  const pos = mesh.geometry.getAttribute('position');
  let left = 0, right = 0, far = 0, pass = 0;
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i) - 35, z = pos.getZ(i), h = pos.getY(i);
    if (z < -120 && z > -160 && x > -9 && x < -3) far = Math.max(far, h);
    if (z > -35 || z < -115) continue;
    if (z > -75 && x > -9 && x < -3) left = Math.max(left, h);
    if (z < -75 && x > 3 && x < 9) right = Math.max(right, h);
    if (Math.abs(x) < 2.5) pass = Math.max(pass, h);
  }
  assert.ok(left > 7 && right > 9 && far > 10);
  assert.ok(pass > 5 && pass < Math.min(left, right));

  const trees = land.getObjectByName('Valley pines');
  assert.ok(trees instanceof InstancedMesh);
  const matrix = new Matrix4(), base = new Vector3();
  let highPines = 0;
  for (let i = 0; i < trees.count; i++) {
    trees.getMatrixAt(i, matrix);
    base.setFromMatrixPosition(matrix);
    if (base.z < -85 && Math.abs(base.x - 35) < 10 && base.y > 5) highPines++;
  }
  assert.ok(highPines > 3);
});

test('wind-carved snow packs continuous slopes and sparse grit in one floor texture', () => {
  const ground = floor(28, 36), { material } = ground;
  assert.ok(material instanceof MeshStandardMaterial);
  const map = material.normalMap;
  assert.ok(map instanceof DataTexture && !material.map && !material.bumpMap);
  const { width, height, data } = map.image;
  assert.ok(data instanceof Uint8Array && data.byteLength < 512 * 512 * 4);
  assert.deepEqual([map.wrapS, map.wrapT], [RepeatWrapping, RepeatWrapping]);
  let along = 0, across = 0, grit = 0;
  for (let i = 0; i < data.length; i += 4) {
    along += Math.abs(data[i]! - 127.5);
    across += Math.abs(data[i + 1]! - 127.5);
    if (data[i + 3]! > 0) grit++;
  }
  assert.ok(along > 0 && across > 1.2 * along);
  assert.ok(grit > 0 && grit < width * height / 10);

  // The first texel's slope uses its neighbour on the far side of each seam.
  for (let y = 0; y < height; y++) {
    const i = y * width * 4;
    const fall: number = data[i + (width - 1) * 4 + 2]! - data[i + 6]!;
    assert.ok((data[i]! - 127.5) * fall >= 0);
  }
  for (let x = 0; x < width; x++) {
    const i = x * 4;
    const fall: number = data[i + (height - 1) * width * 4 + 2]! - data[i + width * 4 + 2]!;
    assert.ok((data[i + 1]! - 127.5) * fall >= 0);
  }
  map.dispose();
  material.dispose();
  ground.geometry.dispose();
});
