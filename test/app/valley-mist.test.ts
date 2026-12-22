import assert from 'node:assert/strict';
import test from 'node:test';
import { Matrix4 } from 'three';
import { missionById } from '../../src/core/data/missions.ts';
import { relief } from '../../src/render/valley/land-relief.ts';
import { makeLandscape } from '../../src/render/valley/landscape.ts';
import { makeValleyMist, saddleBanks } from '../../src/render/valley/mist.ts';
import { release } from '../../src/render/valley/release.ts';

test('valley mist: three low banks follow the saddle outside the field', () => {
  for (const [width, depth] of [[70, 90], [75, 115], [23, 85], [45, 700]] as const) {
    const banks = saddleBanks(width, depth);
    assert.equal(banks.length, 3);
    for (const [i, bank] of banks.entries()) {
      assert.ok(Math.abs(bank.x - width / 2) <= 6);
      assert.ok(bank.z + bank.halfDepth < -24);
      const ground = relief(bank.x, bank.z, width, depth);
      assert.ok(bank.y - bank.halfHeight >= ground && bank.y - bank.halfHeight < ground + 3);
      assert.ok(bank.y + bank.halfHeight < ground + 10);
      assert.ok(bank.halfWidth > 6 * bank.halfHeight);
      assert.ok(bank.halfDepth > 6 * bank.halfHeight);
      if (i > 0) assert.ok(bank.z > banks[i - 1]!.z);
    }
  }
});

test('valley mist: all volumes use one small depth-tested batch', () => {
  const { mesh } = makeValleyMist(70, 90);
  const { material, geometry } = mesh;
  assert.equal(mesh.count, 3);
  assert.equal(geometry.index?.count, 36);
  assert.equal(material.transparent, true);
  assert.equal(material.depthTest, true);
  assert.equal(material.depthWrite, false);
  assert.equal(mesh.castShadow, false);
  assert.equal(mesh.receiveShadow, false);
  assert.deepEqual(Object.keys(material.uniforms), ['mistColor', 'wind']);
  const matrix = new Matrix4();
  for (const [i, bank] of saddleBanks(70, 90).entries()) {
    mesh.getMatrixAt(i, matrix);
    assert.deepEqual(matrix.elements.slice(12, 15).map(Math.fround),
      [bank.x, bank.y, bank.z].map(Math.fround));
  }
});

test('valley mist: wind follows simulation time and reduced motion keeps the same banks still', () => {
  const moving = makeValleyMist(70, 90);
  const still = makeValleyMist(70, 90, true);
  const wind = moving.mesh.material.uniforms.wind!.value;
  moving.update(10);
  const atTen = wind.toArray();
  assert.deepEqual(atTen, [4.4, 1.5]);
  moving.update(10);
  assert.deepEqual(wind.toArray(), atTen);
  moving.update(4);
  assert.deepEqual(wind.toArray(), [1.76, .6]);
  assert.equal(wind, moving.mesh.material.uniforms.wind!.value);
  still.update(10);
  assert.deepEqual(still.mesh.material.uniforms.wind!.value.toArray(), [0, 0]);
  assert.deepEqual(still.mesh.instanceMatrix.array, moving.mesh.instanceMatrix.array);
});

test('valley mist: only daylight missions opt in to the mist mesh', () => {
  const name = 'Distant saddle mist';
  const day = makeLandscape(28, 36, [], missionById(1).modifiers, { reducedMotion: true });
  assert.ok(day.getObjectByName(name));
  assert.equal(typeof day.updateMist, 'function');
  release(day);
  for (const id of [5, 8]) {
    const restricted = makeLandscape(28, 36, [], missionById(id).modifiers, { reducedMotion: false });
    assert.equal(restricted.getObjectByName(name), undefined);
    assert.equal(restricted.updateMist, undefined);
    release(restricted);
  }
  const portrait = makeLandscape(28, 36);
  assert.equal(portrait.getObjectByName(name), undefined);
  release(portrait);
});
