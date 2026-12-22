import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Group, SkinnedMesh, type Object3D } from 'three';
import shop from '../../design/shop.json' with { type: 'json' };
import { uniformLook } from '../../src/app/home.ts';
import { SAATHI_ORDER } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import { cast } from '../../src/render/valley/cast.ts';
import { playerView } from '../../src/render/valley/movement.ts';
import { release } from '../../src/render/valley/release.ts';

function skin(root: Object3D) {
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  return mesh;
}

test('valley uniforms: player and four allies share each palette while foes and role bands stay unchanged', () => {
  const root = new Group();
  function assemble(id?: string) {
    const look = id ? uniformLook(id) : undefined;
    const world = createWorld(missionById(1), 1999, expectedLoadout(1));
    const crowd = cast(look), player = playerView(false, look);
    root.add(crowd.root, player.root);
    for (const kind of SAATHI_ORDER) world.saathi.push({ kind, pos: { ...world.p.pos }, cd: 0 });
    const enemy = spawn(world, 'sipahi', { ...world.p.pos }, 0, false);
    crowd.update(world);
    player.update(world);
    const allies = SAATHI_ORDER.map((_, i) => skin(crowd.root.getObjectByName('ally--' + (i + 1))!));
    const foe = skin(crowd.root.getObjectByName('foe-' + enemy.id)!);
    return { world, player, squad: [skin(player.root), ...allies], foe };
  }
  const baseline = assemble();
  for (const { id, body, dark } of shop.uniforms) {
    const { squad, foe, player, world } = assemble(id);
    assert.equal(foe.geometry, baseline.foe.geometry);
    assert.equal(foe.material, baseline.foe.material);
    for (const [i, mesh] of squad.entries()) {
      const base = baseline.squad[i]!.geometry;
      assert.equal(mesh.material, squad[0]!.material);
      if (body === '4F6B3A' && dark === '34482A') {
        assert.equal(mesh.geometry, base);
        continue;
      }
      const colour = mesh.geometry.getAttribute('color').array;
      const original = base.getAttribute('color').array;
      assert.notDeepEqual(colour, original, id);
      assert.deepEqual(mesh.geometry.index!.array, base.index!.array);
      if (i === 0) continue;
      const uv = mesh.geometry.getAttribute('uv');
      // The pack uses the same webbing atlas as the three role bands, but its
      // straps follow the uniform palette. Identify the bands by their joints.
      const skinIndices = mesh.geometry.getAttribute('skinIndex');
      const joints = new Set<string>();
      for (let k = 0; k < uv.count; k++) if (uv.getX(k) > .875) {
        const joint = mesh.skeleton.bones[skinIndices.getX(k)]!.name;
        if (joint !== 'head' && !joint.endsWith('.upperArm')) continue;
        joints.add(joint);
        for (let j = 0; j < 3; j++) assert.equal(colour[k * 3 + j], original[k * 3 + j], id);
      }
      assert.deepEqual([...joints].sort(), ['head', 'left.upperArm', 'right.upperArm']);
    }
    world.p.passives.helmet = world.p.passives.jacket = 1;
    player.update(world);
    assert.ok(squad[0]!.geometry.index!.count <= 22736 * 3);
  }
  release(root);
});
