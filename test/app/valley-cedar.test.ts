import assert from 'node:assert/strict';
import test from 'node:test';
import { pines } from '../../src/render/valley/land-pines.ts';
import { release } from '../../src/render/valley/release.ts';

test('cedar: soft snow loads have cold undersides and sunlit crowns on the existing atlas', () => {
  const trees = pines(28,36,[]);
  const { data, width, height } = trees.material.map!.image as { data: Uint8Array; width: number; height: number };
  assert.deepEqual([width,height],[256,128]);
  const loads = [];
  for (let panel = 0; panel < 4; panel++) {
    const ox = panel < 2 ? 20 : 138, oy = panel % 2 * 64;
    const shades = new Set<number>();
    let pixels = 0, raised = 0;
    for (let y = 6; y < 58; y++) for (let x = 0; x < 108; x++) {
      const i = 4*((y+oy)*width + x+ox);
      if (data[i+2]! < 130 || !data[i+3]) continue;
      pixels++;
      shades.add(data[i]!);
      if (data[i+width*4+2]! > 130 && data[i+width*4]! > data[i]!+10) raised++;
    }
    if (panel) assert.ok(shades.size >= 16 && raised > 25);
    loads.push(pixels);
  }
  assert.equal(loads[0],0);
  assert.ok(loads[1]! < loads[2]! && loads[1]! < loads[3]!);
  release(trees);
});

test('cedar: fissured bark and tapering old wood show between needle sprays', () => {
  const trees = pines(28,36,[]);
  const { width, height, data } = trees.material.map!.image as { data: Uint8Array; width: number; height: number };
  const bark = new Set<number>();
  for (let x = 1; x < 15; x++) for (let y = 0; y < height; y++) {
    const i = 4*(x+y*width);
    assert.equal(data[i+3],255);
    bark.add(data[i]!);
  }
  assert.ok(bark.size > 24);
  for (let panel = 0; panel < 4; panel++) {
    const ox = panel < 2 ? 20 : 138, oy = panel % 2 * 64;
    let root = 0, tip = 0;
    for (let x = 0; x < 104; x++) for (let y = 6; y < 58; y++) {
      const i = 4*((y+oy)*width + x+ox);
      if (data[i]! <= data[i+1]! || data[i+2]! >= 100) continue;
      if (x < 36) root++;
      if (x >= 68) tip++;
    }
    assert.ok(root >= 45 && root > 2*tip);
  }
  release(trees);
});

test('cedar: each old limb meets the trunk and the spray twists toward the tip', () => {
  const trees = pines(28,36,[]);
  const pos = trees.geometry.getAttribute('position'), uv = trees.geometry.getAttribute('uv');
  let limbs = 0, twisted = 0;
  for (let i = 0; i < pos.count; i++) {
    if (uv.getX(i) < 16/256 || uv.getY(i)%.5 > .1 || uv.getX(i) >= uv.getX(i+1)) continue;
    const t = (37.5-uv.getY(i)%0.5*128)/((uv.getY(i+2)-uv.getY(i))*128);
    const x = pos.getX(i)*(1-t) + pos.getX(i+2)*t;
    const z = pos.getZ(i)*(1-t) + pos.getZ(i+2)*t;
    assert.ok(Math.hypot(x,z) < .0015);
    const slope = (a: number) => Math.hypot(pos.getX(a)-pos.getX(a+2),
      pos.getZ(a)-pos.getZ(a+2))/(pos.getY(a+2)-pos.getY(a));
    if (Math.abs(slope(i) - slope(i+1)) > .12) twisted++;
    limbs++;
  }
  assert.ok(limbs > 60 && twisted > limbs/2);
  release(trees);
});

test('cedar: filtered edges retain needle colours without filling the transparent gaps', () => {
  const trees = pines(28,36,[]);
  const { width, height, data } = trees.material.map!.image as { data: Uint8Array; width: number; height: number };
  let fringe = 0, opaque = 0;
  for (let x = 19; x < width-1; x++) for (let y = 1; y < height-1; y++) {
    const i = 4*(y*width+x);
    if (data[i+3]) opaque++;
    else if (data[i+7] || data[i-1]) {
      fringe++;
      assert.ok(data[i+1]! > 0);
    }
  }
  assert.ok(fringe > 500 && opaque < 8700);
  release(trees);
});
