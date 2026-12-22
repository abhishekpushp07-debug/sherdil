import assert from 'node:assert/strict';
import test from 'node:test';
import { Box3, MeshStandardMaterial, Raycaster, Vector3 } from 'three';
import { makePost } from '../../src/render/valley/object-structures.ts';

test('outpost: snow pitches away from the ridge inside the collision circle in one draw', () => {
  const post = makePost(2.3, 1);
  const roof = new Box3().setFromObject(post).max.y;
  const pos = post.geometry.getAttribute('position');
  const tint = post.geometry.getAttribute('color');
  const sides = new Set<number>();
  assert.ok(roof > 2.9 && roof < 3.6);
  assert.ok(post.material instanceof MeshStandardMaterial && post.material.map);
  assert.ok(pos.count < 16000 && post.children.length === 0);
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), y = pos.getY(i);
    assert.ok(Math.hypot(x, pos.getZ(i)) <= 2.31);
    if (Math.abs(x) > 1.45 && tint.getZ(i) > .57 && y > 1.9 && y < roof - .55) sides.add(Math.sign(x));
  }
  assert.deepEqual([...sides].sort(), [-1, 1]);
});

test('outpost: weathered cedar grain follows the boards on the shared atlas', () => {
  const post = makePost(1,16);
  const map = post.material.map!;
  assert.equal(map, post.material.bumpMap);
  const { width, height, data } = map.image as { width: number; height: number; data: Uint8Array };
  assert.deepEqual([width,height],[256,256]);
  let along = 0, across = 0;
  for (let y = 0; y < height-1; y++) for (let x = 0; x < 158; x++) {
    const i = 4*(width*y+x);
    along += Math.abs(data[i]! - data[i+4]!);
    across += Math.abs(data[i]! - data[i+4*width]!);
  }
  assert.ok(across > 2*along, 'cedar fibres run along the timber');
});

test('outpost: rough-cut fieldstone meets the timber sill in irregular courses', () => {
  const post = makePost(1,7);
  const pos = post.geometry.getAttribute('position'), normals = post.geometry.getAttribute('normal');
  assert.ok(pos.count / 3 <= 2964);
  const joints = new Set<number>();
  let bevels = 0;
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), y = pos.getY(i), z = pos.getZ(i);
    if (x < .04 || x > .53 || y > .267 || z < .492 || z > .55) continue;
    joints.add(Math.round(y * 1000));
    if (normals.getZ(i) > .15 && normals.getZ(i) < .9) bevels++;
  }
  assert.ok(joints.size > 20 && bevels > 20);
});

test('outpost: settled snow bridges the ridge and curls over the gable', () => {
  for (const seed of [1,7,16]) {
    const post = makePost(1,seed);
    const pos = post.geometry.getAttribute('position'), tint = post.geometry.getAttribute('color');
    const ridge = new Set<number>();
    let lip = false;
    for (let i = 0; i < pos.count; i++) {
      const x = pos.getX(i), y = pos.getY(i), z = pos.getZ(i);
      assert.ok(Math.hypot(x,z) <= 1);
      if (y < .88 || tint.getZ(i) < .54) continue;
      if (Math.abs(x) < .001 && y > 1.35) ridge.add(Math.round(z * 100));
      if (z > .635 && Math.abs(x) > .28) lip = true;
    }
    assert.ok(ridge.size >= 5 && lip);
  }
});

test('outpost: packed snow settles into the terrain around a low doorway path', () => {
  const post = makePost(1,1);
  const pos = post.geometry.getAttribute('position'), tint = post.geometry.getAttribute('color');
  let sill = 0, wall = 0, grounded = false;
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), y = pos.getY(i), z = pos.getZ(i);
    if (y > .12 || z < .52 || tint.getZ(i) < .5) continue;
    if (Math.abs(x+.226) < .09) sill = Math.max(sill,y);
    if (x > 0) wall = Math.max(wall,y);
    if (z > .67 && y < .001) grounded = true;
  }
  assert.ok(grounded && sill > 0 && sill < .022 && wall > .04);
});

test('outpost: a worn latch stands clear of the boards and frost catches along the panes', () => {
  const post = makePost(1,1);
  const { data } = post.material.map!.image as { data: Uint8Array };
  let rim = 0, inside = 0;
  for (let pane = 0; pane < 3; pane++) for (let y = 41; y < 54; y++) {
    const i = 4*(y*256 + 160 + pane*32);
    rim += data[i+8]!;
    inside += data[i+64]!;
  }
  assert.ok(rim > inside*1.62);
  const front = new Raycaster(new Vector3(-.186,.399,.8),new Vector3(0,0,-1));
  const [lever] = front.intersectObject(post);
  assert.ok(lever && lever.point.z > .643);
});

test('outpost: snow tapers into the ground at every open bank edge', () => {
  const post = makePost(1,16);
  const pos = post.geometry.getAttribute('position'), tint = post.geometry.getAttribute('color');
  const edges = new Set<number>();
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), y = pos.getY(i), z = pos.getZ(i);
    if (y >= -.001 || tint.getZ(i) < .5) continue;
    if (z > .66) edges.add(0);
    if (Math.abs(x) > .65) edges.add(Math.sign(x));
    assert.ok(y > -.015);
  }
  assert.deepEqual([...edges].sort(),[-1,0,1]);
});
