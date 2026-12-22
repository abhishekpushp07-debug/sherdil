import assert from 'node:assert/strict';
import { test } from 'node:test';
import { BufferAttribute, Mesh, PlaneGeometry } from 'three';
import type { Obstacle } from '../../src/core/types.ts';
import { METRE } from '../../src/render/valley/camera.ts';
import { bakeCoverContact } from '../../src/render/valley/land-contact.ts';

const color = [0.64, 0.8, 0.92];
const size = 36, subdivisions = 4;
const cells = size * subdivisions;

function floor(): Mesh {
  const geometry = new PlaneGeometry(size, size, cells, cells).rotateX(-Math.PI / 2).translate(size / 2, 0, size / 2);
  const colors = new Float32Array(geometry.getAttribute('position').count * 3);
  for (let i = 0; i < colors.length; i += 3) colors.set(color, i);
  geometry.setAttribute('color', new BufferAttribute(colors, 3));
  const mesh = new Mesh(geometry);
  mesh.receiveShadow = true;
  return mesh;
}

function obstacle(kind: Obstacle['kind'], x: number, z: number): Obstacle {
  return { kind, pos: { x: METRE * x, y: METRE * z }, r: METRE * 2 };
}

function sampled(ground: Mesh, x: number, z: number): number[] {
  const colors = ground.geometry.getAttribute('color');
  const i = z * subdivisions * (cells + 1) + x * subdivisions;
  return [colors.getX(i), colors.getY(i), colors.getZ(i)];
}

test('valley contact: solid bases shade locally without shifting snow hue or geometry', () => {
  const ground = floor();
  const untouched = sampled(ground, 11, 11);
  const positions = ground.geometry.getAttribute('position').array.slice();
  const material = ground.material;
  const covers = [obstacle('rock', 3, 3), obstacle('post', 11, 11),
    obstacle('sandbag', 20, 20), obstacle('truck', 29, 29)];
  bakeCoverContact(ground, covers);

  for (const { pos } of covers) {
    const shade = sampled(ground, pos.x / METRE, pos.y / METRE);
    const factor = shade[0]! / untouched[0]!;
    assert.ok(factor < 0.76 && factor > 0.62);
    for (let channel = 1; channel < 3; channel++) {
      assert.ok(Math.abs(shade[channel]! / untouched[channel]! - factor) < 0.000001);
    }
  }
  assert.ok(sampled(ground, 21.5, 20)[0]! < sampled(ground, 20, 21.5)[0]!, 'sandbags shade along the row of sacks');
  assert.ok(sampled(ground, 29, 30.5)[0]! < sampled(ground, 30.5, 29)[0]!, 'the truck shades along its chassis');
  assert.deepEqual(sampled(ground, 8, 8), untouched);
  assert.deepEqual(ground.geometry.getAttribute('position').array, positions);
  assert.equal(ground.material, material);
  assert.equal(ground.receiveShadow, true);
});

test('valley contact: shading clips at both mesh edges and overlapping cover stays subtle', () => {
  const ground = floor();
  const overlap = floor();
  const edge = obstacle('rock', 0, 36);
  bakeCoverContact(ground, [edge]);
  bakeCoverContact(overlap, [edge, edge, obstacle('ice', 5, 5), obstacle('wire', 8, 8)]);
  const colors = ground.geometry.getAttribute('color').array;
  assert.deepEqual(colors, overlap.geometry.getAttribute('color').array);
  assert.ok(Array.from(colors).every(Number.isFinite));
  assert.ok(sampled(ground, 0, 36)[0]! < sampled(ground, 3, 36)[0]!);
  assert.deepEqual(sampled(ground, 36, 0), sampled(ground, 5, 5));
  assert.deepEqual(sampled(ground, 36, 36), sampled(ground, 8, 8));
});
