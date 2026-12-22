import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DataTexture, Matrix4, Mesh, Vector3 } from 'three';
import { DT } from '../../src/core/data/arsenal.ts';
import { bootContact } from '../../src/render/valley/boot-contact.ts';
import { bootImpression } from '../../src/render/valley/boot-impression.ts';
import { release } from '../../src/render/valley/release.ts';

function stampImage(map: unknown) {
  assert.ok(map instanceof DataTexture);
  return map.image as { width: number; height: number; data: Uint8Array };
}

test('boot imprint: contact follows the snowy side of a sloping seam', () => {
  const sample = (x: number, z: number) => x > 0 ? undefined : -.25 * x + .018 * z;
  const layer = bootContact(sample);
  layer.place(0, new Matrix4().makeTranslation(0, .08, 0));
  layer.finish();
  const positions = layer.mesh.geometry.getAttribute('position');
  const colours = layer.mesh.geometry.getAttribute('color');
  let visible = 0;
  for (let i = 0; i < colours.count; i++) {
    if (!colours.getW(i)) continue;
    const height = sample(positions.getX(i), positions.getZ(i));
    assert.notEqual(height, undefined);
    assert.ok(Math.abs(positions.getY(i) - height! - .005) < 1e-6);
    visible++;
  }
  assert.ok(visible > 0);
  release(layer.mesh);
});

test('boot imprint: the low edge shades more strongly on a banked sole', () => {
  const layer = bootContact(() => 0);
  const tilt = .52;
  const boot = new Matrix4().makeRotationZ(tilt).setPosition(0, .08 * Math.cos(tilt) + .065 * Math.sin(tilt), 0);
  const centre = new Vector3(0, -.08, 0).applyMatrix4(boot);
  layer.place(0, boot);
  layer.finish();
  const positions = layer.mesh.geometry.getAttribute('position');
  const colours = layer.mesh.geometry.getAttribute('color');
  let near = 0, lifted = 0;
  for (let i = 0; i < colours.count / 2; i++) {
    if (positions.getX(i) < centre.x) near = Math.max(near, colours.getW(i));
    else lifted = Math.max(lifted, colours.getW(i));
  }
  assert.ok(lifted > 0 && near > 2 * lifted);
  release(layer.mesh);
});

test('boot imprint: heel and forefoot chevrons compress snow inside a feathered two-triangle stamp', () => {
  const { geometry, material } = bootImpression(1);
  assert.equal(geometry.getIndex()?.count, 6);
  const map = material.map;
  assert.ok(map instanceof DataTexture && material.transparent && !material.depthWrite);
  const { width, height, data } = stampImage(map);
  function pixel(u: number, v: number): readonly number[] {
    const i = 4 * (Math.floor(v * height) * width + Math.floor(u * width));
    return Array.from(data.slice(i, i + 4));
  }
  const fore = pixel(.5, .64), heel = pixel(.5, .23), arch = pixel(.5, .39);
  assert.ok(fore[3]! > arch[3]! + 45 && heel[3]! > arch[3]! + 45);
  assert.ok(fore[0]! < arch[0]! && heel[0]! < arch[0]!);
  assert.equal(pixel(.015, .015)[3], 0);
  release(new Mesh(geometry, material));
});

test('boot imprint: compacted snow has repeatable grains through the arch', () => {
  const first = bootImpression(1), next = bootImpression(1);
  const { width, data } = stampImage(first.material.map);
  const tones = new Set<number>();
  for (let y = 46; y < 53; y++) for (let x = 27; x < 37; x++) {
    const i = (y * width + x) * 4;
    tones.add(data[i]!);
    assert.ok(data[i + 3]! > 30);
  }
  assert.ok(tones.size >= 6);
  assert.equal(stampImage(next.material.map).data, data);
  assert.notEqual(next.material.map, first.material.map);
  release(new Mesh(first.geometry, first.material));
  release(new Mesh(next.geometry, next.material));
});

test('boot imprint: settling follows simulation time and leaves each print in place', () => {
  for (const storm of [false, true]) {
    const imprint = bootImpression(4, storm);
    const { geometry, material } = imprint;
    const shader = {
      vertexShader: '#include <begin_vertex>', fragmentShader: '#include <map_fragment>', uniforms: {},
    } as Parameters<typeof material.onBeforeCompile>[0];
    material.onBeforeCompile(shader, {} as Parameters<typeof material.onBeforeCompile>[1]);
    imprint.stamp(1, 11);
    imprint.stamp(3, 44);
    const points = geometry.getAttribute('position').array.slice();
    imprint.age(300);
    imprint.age(300);
    assert.equal(shader.uniforms.impressionTick?.value, 300);
    assert.equal(shader.uniforms.impressionSettle?.value, (storm ? 11 : 30) / DT);
    const birth = geometry.getAttribute('impressionBirth');
    assert.equal(birth.getX(1), 11);
    assert.equal(birth.getX(3), 44);
    assert.deepEqual(geometry.getAttribute('position').array, points);
    assert.match(shader.fragmentShader, /diffuseColor\.a \*= impressionVisibility/);
    release(new Mesh(geometry, material));
  }
});
