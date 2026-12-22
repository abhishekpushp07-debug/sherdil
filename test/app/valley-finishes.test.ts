import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Color, Group, SkinnedMesh, type Object3D } from 'three';
import shop from '../../design/shop.json' with { type: 'json' };
import { DEFAULT_LOOK, gunColour } from '../../src/render/look.ts';
import { release } from '../../src/render/valley/release.ts';
import { makePlayerSoldier, makeSaathi } from '../../src/render/valley/soldier.ts';

function skin(scene: Group, root: Object3D) {
  scene.add(root);
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  return mesh;
}

test('valley finishes: all eight rifle finishes leave gloves, geometry and grips unchanged', () => {
  const scene = new Group();
  for (const make of [makePlayerSoldier, (look = DEFAULT_LOOK) => makeSaathi('#907757',look)]) {
    const base = skin(scene,make().root);
    const original = base.geometry, colors = original.getAttribute('color');
    const rifle = base.skeleton.bones.findIndex(b => b.name === 'rifle');
    assert.ok(rifle >= 0);
    const finishes = new Set<string>();
    for (const { id } of shop.guns) {
      const look = { ...DEFAULT_LOOK, gun: gunColour(id) };
      const mesh = skin(scene,make(look).root), shape = mesh.geometry;
      assert.equal(shape,skin(scene,make(look).root).geometry);
      assert.equal(shape === original, id === 'steel');
      assert.equal(mesh.material, base.material);
      assert.deepEqual(shape.index!.array,original.index!.array);
      for (const key of ['skinIndex','skinWeight','position','normal','uv']) {
        assert.deepEqual(shape.getAttribute(key).array,original.getAttribute(key).array,id);
      }
      const next = shape.getAttribute('color'), joints = shape.getAttribute('skinIndex');
      const samples: number[] = [];
      for (let i=0;i<next.count;i++) {
        for (let k=0;k<3;k++) {
          const c = next.array[3*i+k]!;
          if (joints.getX(i) === rifle) samples.push(c);
          else assert.equal(c,colors.array[3*i+k]);
        }
      }
      finishes.add(samples.join(','));
    }
    assert.equal(finishes.size,8);
  }
  release(scene);
});

test('valley finishes: three tabs sit on the outer left sleeve from saffron down, within budget', () => {
  const scene = new Group();
  const swatches = [0xff9933,0xffffff,0x138808].map(v => new Color(v));
  for (const ally of [false,true]) {
    const look = { ...DEFAULT_LOOK, patch: true };
    const actor = ally ? makeSaathi('#2898c4',look) : makePlayerSoldier(look);
    const mesh = skin(scene,actor.root), g = mesh.geometry;
    assert.ok(g.index!.count/3 <= (ally ? 3652 : 22736));
    const joint = mesh.skeleton.bones.findIndex(b => b.name === 'left.upperArm');
    const joints = g.getAttribute('skinIndex'), dye = g.getAttribute('color'), pos = g.getAttribute('position');
    const normal = g.getAttribute('normal');
    const y = swatches.map(c => {
      const heights: number[] = [];
      for (let i=0;i<pos.count;i++) {
        if (joints.getX(i) !== joint || Math.abs(c.r-dye.getX(i))+Math.abs(c.g-dye.getY(i))+Math.abs(c.b-dye.getZ(i)) > .00001) continue;
        assert.ok(normal.getX(i)<-.95);
        heights.push(pos.getY(i));
      }
      assert.equal(heights.length,4);
      return Math.max(...heights);
    });
    assert.ok(y[0]! > y[1]! && y[1]! > y[2]!);
  }
  release(scene);
});
