import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Bone, Color, Group, SkinnedMesh, Vector3 } from 'three';
import { DEFAULT_LOOK, type HelmetId } from '../../src/render/look.ts';
import { release } from '../../src/render/valley/release.ts';
import { soldierArmour } from '../../src/render/valley/soldier-armour.ts';
import { tailor } from '../../src/render/valley/soldier-mesh.ts';
import { makePlayerSoldier, makeSaathi } from '../../src/render/valley/soldier.ts';

const helmets: HelmetId[] = ['standard', 'net', 'snowcover', 'goggles', 'stripe', 'gold'];

function uniform(root: Group, actor: ReturnType<typeof makePlayerSoldier>) {
  root.add(actor.root);
  const mesh = actor.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  return mesh;
}

test('valley helmets: cache each worn cover by helmet, uniform and squad band', () => {
  const root = new Group();
  for (const band of [undefined, '#5fadb2']) {
    const wear = (helmet?: HelmetId, body = DEFAULT_LOOK.body) => {
      const look = helmet ? { ...DEFAULT_LOOK, body, helmet } : undefined;
      return uniform(root, band ? makeSaathi(band, look) : makePlayerSoldier(look));
    };
    const baseline = wear();
    assert.equal(wear('standard').geometry, baseline.geometry);
    const patterns = new Set();
    for (const helmet of helmets) {
      const worn = wear(helmet);
      assert.equal(worn.material, baseline.material);
      assert.equal(worn.geometry, wear(helmet).geometry);
      assert.notEqual(worn.geometry, wear(helmet, '#545448').geometry);
      if (band) assert.notEqual(worn.geometry, uniform(root, makeSaathi('#a37652', { ...DEFAULT_LOOK, helmet })).geometry);
      patterns.add(worn.geometry);
    }
    assert.equal(patterns.size, helmets.length);
  }
  release(root);
});

test('valley helmets: thin cords and paired lens rims stay on the same head skin', () => {
  const head = new Bone();
  for (const detail of [true, false]) {
    const cut = tailor([head], detail);
    cut.tape(head, 0x6d6347, [[0,.22,.14],[0,.3,0],[0,.22,-.14]], [-.005,0,0], true);
    for (const side of [-1, 1]) {
      cut.lathe(head,.224,[[.16,.037,0x24251e],[.164,.031,0x20201e],[.168,0,0x566c78]], .045*side);
    }
    const geometry = cut.geometry(), pos = geometry.getAttribute('position');
    const rims = new Set<number>();
    let cord = 0;
    for (let i = 0; i < pos.count; i++) {
      if (pos.getZ(i) > -.15) cord++;
      else rims.add(Math.sign(pos.getX(i)));
    }
    assert.deepEqual([...rims], [-1, 1]);
    assert.equal(cord, (detail ? 3 : 2) * 3);
    geometry.dispose();
  }
});

function crown(helmet: HelmetId, detail: boolean) {
  const look = { ...DEFAULT_LOOK, helmet };
  const root = new Group(), actor = detail ? makePlayerSoldier(look) : makeSaathi('#5fadb2', look);
  const mesh = uniform(root, actor);
  const joint = mesh.skeleton.bones.findIndex(bone => bone.name === 'head');
  const g = mesh.geometry, joints = g.getAttribute('skinIndex'), rgb = g.getAttribute('color');
  const pos = g.getAttribute('position'), uv = g.getAttribute('uv');
  const points = [];
  for (let i = 0; i < pos.count; i++) {
    if (joints.getX(i) !== joint) continue;
    const p = new Vector3().fromBufferAttribute(pos,i).applyMatrix4(mesh.skeleton.boneInverses[joint]!);
    if (p.y < .16) continue;
    points.push({ ...p, tint: new Color().fromBufferAttribute(rgb,i).getHex(), u: uv.getX(i) });
  }
  if (detail) soldierArmour(actor.root)({ helmet: 1, jacket: 1, dawai: 0 });
  else assert.ok(points.some(p => p.tint === 0x5fadb2 && p.u > .875), 'saathi role band');
  assert.ok(mesh.geometry.index!.count / 3 <= (detail ? 22736 : 3652), 'skin budget');
  release(root);
  return points;
}

test('valley helmets: diagonal olive cords follow both slopes of the net', () => {
  for (const detail of [true, false]) {
    const points = crown('net', detail);
    for (const tint of [0x5a5338, 0x776b46]) {
      const cord = points.filter(p => p.tint === tint);
      assert.ok(cord.some(p => p.y > .29));
      assert.ok(cord.some(p => p.z > .12) && cord.some(p => p.z < -.12));
      for (const p of cord) {
        const radius = Math.hypot(p.x/.121, (p.y-.192)/.107, p.z/.147);
        assert.ok(radius >= (p.y < .2 ? .84 : .98) && radius <= 1.1);
      }
    }
  }
});

test('valley helmets: snow cover uses pale canvas and a gathered hem above the rim', () => {
  for (const detail of [true, false]) {
    const points = crown('snowcover', detail);
    const canvas = points.filter(p => p.u > .5 && p.u < .875);
    assert.ok(canvas.some(p => p.tint === 0xf5f8f8 && p.y > .29));
    assert.ok(canvas.some(p => p.tint === 0xc4cbd0 && p.y < .25));
    assert.ok(points.some(p => p.tint === 0x282923 && p.y < .17));
  }
});

test('valley helmets: two recessed glacier lenses stow above eye level', () => {
  for (const detail of [true, false]) {
    const points = crown('goggles', detail);
    for (const side of [-1, 1]) {
      const lens = points.filter(p => side*p.x > 0 && p.z < -.148 && p.y > .18);
      const centre = lens.find(p => p.tint === 0x253f47);
      assert.ok(centre && Math.abs(side*centre.x-.045) < .001 && Math.abs(centre.y-.224) < .001);
      assert.ok(lens.some(p => p.z < centre.z && Math.hypot(p.x-centre.x, p.y-centre.y) > .03));
    }
  }
});

test('valley helmets: one ochre tape runs from brow to nape', () => {
  for (const detail of [true, false]) {
    const points = crown('stripe', detail);
    const tape = points.filter(p => p.u > .875 && (p.tint >> 16) > 210 && (p.tint & 255) < 120);
    assert.ok(tape.some(p => p.z > .14) && tape.some(p => p.z < -.14));
    assert.ok(tape.some(p => p.y > .298));
    assert.ok(tape.every(p => Math.abs(p.x) < .025));
  }
});

test('valley helmets: burnished gold shell has a lighter rolled edge', () => {
  for (const detail of [true, false]) {
    const points = crown('gold', detail);
    assert.ok(points.some(p => p.y > .29 && p.tint === 0xd9b765 && p.u > .5));
    assert.ok(points.some(p => p.y < .24 && p.tint === 0xc3a866 && p.u === 0));
  }
});
