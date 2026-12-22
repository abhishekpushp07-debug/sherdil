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
