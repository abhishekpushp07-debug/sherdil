import assert from 'node:assert/strict';
import test from 'node:test';
import { DataTexture } from 'three';
import { makeTruck } from '../../src/render/valley/object-structures.ts';
import { release } from '../../src/render/valley/release.ts';

test('truck: four loaded tyres flatten at the snow and surround inset steel rims', () => {
  const truck = makeTruck(1,2);
  const pos = truck.geometry.getAttribute('position'), colour = truck.geometry.getAttribute('color');
  assert.equal(truck.children.length,0);
  assert.ok(pos.count/3 <= 2200);
  for (const side of [-1,1]) for (const center of [-.60,.53]) {
    let front = 0, back = 0, rim = 0, dish = 0;
    for (let i = 0; i < pos.count; i++) {
      const x = side*pos.getX(i)/.96, y = pos.getY(i), z = pos.getZ(i)/.96-center;
      if (x < .34 || x > .55 || Math.abs(z) > .22 || colour.getZ(i) > .26) continue;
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

test('truck: wheel arches, packed snow and a cab step meet the chassis on each side', () => {
  const truck = makeTruck(1,7);
  const pos = truck.geometry.getAttribute('position'), colour = truck.geometry.getAttribute('color');
  assert.ok(pos.count/3 <= 2200);
  for (const side of [-1,1]) {
    let step = false;
    const arches = new Set<number>(), snow = new Set<number>();
    for (let i = 0; i < pos.count; i++) {
      const x = side*pos.getX(i)/.96, y = pos.getY(i), z = pos.getZ(i)/.96;
      if (x > .49 && Math.abs(z+.175) < .2 && y > .18 && y < .31) step = true;
      if (x > .50 && y > .445 && y < .5) arches.add(Math.sign(z));
      if (x > .46 && y > .01 && y < .05 && colour.getZ(i) > .26) snow.add(Math.sign(z));
    }
    assert.ok(step);
    assert.deepEqual([...arches].sort(),[-1,1]);
    assert.deepEqual([...snow].sort(),[-1,1]);
  }
  release(truck);
});

test('truck: worn steel shares a small colour and bump atlas within the same draw', () => {
  const a = makeTruck(1,1), b = makeTruck(2.3,7);
  const map = a.material.map;
  assert.ok(map instanceof DataTexture && map === b.material.map && map === a.material.bumpMap);
  assert.deepEqual([map.image.width,map.image.height],[128,128]);
  assert.equal(a.geometry.groups.length,0);
  const uv = a.geometry.getAttribute('uv');
  assert.ok(uv.count === a.geometry.getAttribute('position').count);
  let minimum = 1, maximum = 0;
  for (let i = 0; i < uv.count; i++) {
    assert.ok(uv.getX(i) >= 0 && uv.getX(i) <= 1 && uv.getY(i) >= 0 && uv.getY(i) <= 1);
    if (uv.getX(i) < .5) {
      minimum = Math.min(minimum,uv.getY(i));
      maximum = Math.max(maximum,uv.getY(i));
    }
  }
  assert.ok(maximum-minimum > .75);
  let disposed = 0;
  map.addEventListener('dispose',() => disposed++);
  release(a);
  assert.equal(disposed,1);
  const replacement = makeTruck(1,1);
  assert.notEqual(replacement.material.map,map);
  release(replacement);
  release(b);
});

test('truck: each tyre wraps deep tread across both edges with a radial hub pattern', () => {
  const truck = makeTruck(1,11);
  const pos = truck.geometry.getAttribute('position'), uv = truck.geometry.getAttribute('uv');
  for (const side of [-1,1]) for (const center of [-.6,.53]) {
    const shoulder = new Set<number>();
    let rim = false;
    for (let i = 0; i < pos.count; i++) {
      const x = side*pos.getX(i)/.96, y = pos.getY(i), z = pos.getZ(i)/.96-center;
      if (x < .35 || x > .55 || Math.abs(z) > .2211 || y > .44) continue;
      const u = uv.getX(i), v = uv.getY(i);
      if (u > .5 && u < .75 && v > .5 && v < .75) shoulder.add(Math.round(x*1000));
      if (u > .5 && v < .5 && Math.abs(Math.hypot(u-.75,v-.25)-.109) < .001) rim = true;
    }
    assert.deepEqual([...shoulder].sort(),[354,479]);
    assert.ok(rim);
  }
  release(truck);
});

test('truck: both windscreen panes share a continuous reflected ridge across the gasket', () => {
  const truck = makeTruck(1,3);
  const pos = truck.geometry.getAttribute('position'), uv=truck.geometry.getAttribute('uv');
  const left: number[] = [], right: number[] = [];
  for (let i = 0; i < pos.count; i++) {
    if (pos.getZ(i) > -.38 || pos.getY(i) < .67 || uv.getY(i) < .76 || uv.getX(i) <= .5) continue;
    (pos.getX(i) < 0 ? left : right).push(uv.getX(i));
  }
  assert.ok(left.length && right.length);
  const mullion = Math.min(...left) - Math.max(...right);
  assert.ok(mullion > 0 && mullion < .025);
  assert.ok(Math.max(...left)-Math.min(...right) > .39);
  release(truck);
});

test('truck: cargo boards and stacked crates retain grain beneath the hold-down straps', () => {
  const truck = makeTruck(1,9);
  const pos = truck.geometry.getAttribute('position'), uv = truck.geometry.getAttribute('uv');
  const boards = new Set<number>(), straps = new Set<number>();
  let crate = false, gate = false;
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i)/.96, y = pos.getY(i), z = pos.getZ(i)/.96;
    if (uv.getX(i) > .75 && uv.getY(i) > .5 && uv.getY(i) < .75) {
      if (Math.abs(x) > .44 && z > .2) boards.add(Math.sign(x));
      if (Math.abs(x) < .4 && y > .68) crate = true;
      if (z > .87 && y > .36) gate = true;
    }
    if (x < 0 && z > .26 && z < .6 && y > .763 && uv.getX(i) < .5) {
      straps.add(Math.sign(x+.14));
    }
  }
  assert.ok(crate && gate);
  assert.deepEqual([...boards].sort(),[-1,1]);
  assert.deepEqual([...straps].sort(),[-1,1]);
  release(truck);
});

test('truck: inner skirts close the wheel wells and bezels surround both lamp lenses', () => {
  const truck = makeTruck(1,9);
  const pos = truck.geometry.getAttribute('position');
  for (const side of [-1,1]) {
    const skirt = new Set<number>(), lamp = new Set<number>();
    for (let i = 0; i < pos.count; i++) {
      const x = side*pos.getX(i)/.96, y = pos.getY(i), z = pos.getZ(i)/.96;
      if (Math.abs(x-.465) < .001 && y < .32 && Math.abs(z) > .7) skirt.add(Math.sign(z));
      const d = Math.hypot(x-.334,y-.481);
      if (z < -.865 && d < .06) lamp.add(Math.round(d*1000));
    }
    assert.deepEqual([...skirt].sort(),[-1,1]);
    assert.ok(lamp.has(0) && lamp.has(43) && lamp.has(56));
  }
  release(truck);
});
