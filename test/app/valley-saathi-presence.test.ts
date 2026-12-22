import assert from 'node:assert/strict';
import test from 'node:test';
import { Group, SkinnedMesh, Vector3 } from 'three';
import { DT, PLAYER, SAATHI_SPEED } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import { cast } from '../../src/render/valley/cast.ts';
import { release } from '../../src/render/valley/release.ts';
import { makeSaathi } from '../../src/render/valley/soldier.ts';

function rehearsal() {
  const world = createWorld(missionById(4), 1999, expectedLoadout(4));
  world.enemies.length = 0;
  const ally = { kind: 'rifle' as const, pos: { x: world.p.pos.x - 36, y: world.p.pos.y + 30 }, cd: 0 };
  world.saathi.push(ally);
  const squad = cast();
  squad.update(world);
  const actor = squad.root.getObjectByName('ally--1')!;
  return { world, ally, squad, actor };
}

test('saathi presence: a search retry has no recoil and a recorded volley still does', () => {
  function rifleAt(cooldown: number) {
    const { world, ally, squad, actor } = rehearsal();
    ally.cd = cooldown;
    world.tick = 1;
    squad.update(world);
    const rifle = actor.getObjectByName('rifle')!;
    const pose = [rifle.position.toArray(), rifle.quaternion.toArray()];
    release(squad.root);
    return pose;
  }
  const resting = rifleAt(0);
  assert.deepEqual(rifleAt(.2), resting);
  assert.notDeepEqual(rifleAt(.45), resting);
});

test('saathi presence: formation steps stay taller than full catch-up strides', () => {
  function averageHeight(speed: number) {
    const { world, ally, squad, actor } = rehearsal();
    const hips = actor.getObjectByName('hips')!;
    let samples = 0;
    for (world.tick = 1; world.tick <= 75; world.tick++) {
      ally.pos.x += speed * DT;
      squad.update(world);
      if (world.tick > 15) samples += hips.position.y;
    }
    release(squad.root);
    return samples / 60;
  }
  assert.ok(averageHeight(PLAYER.speed) > averageHeight(SAATHI_SPEED) + .025);
});

test('saathi presence: the at-ease pose lowers the weapon and keeps both grips', () => {
  const { world, ally, squad, actor } = rehearsal();
  const rifle = actor.getObjectByName('rifle')!;
  const bore = () => new Vector3(0, 0, -1).transformDirection(rifle.matrixWorld).y;
  actor.updateMatrixWorld(true);
  const rest = bore();
  assert.ok(rest < -.16);
  for (const side of ['left', 'right']) {
    const wrist = actor.getObjectByName(side + '.forearm')!;
    const grip = actor.getObjectByName(side + '.grip')!;
    assert.ok(wrist.localToWorld(new Vector3(0, -.308, 0)).distanceTo(grip.getWorldPosition(new Vector3())) < .001);
  }
  ally.cd = .45;
  world.tick++;
  squad.update(world);
  actor.updateMatrixWorld(true);
  assert.ok(bore() > rest + .10);
  release(squad.root);
});

test('saathi presence: role packs change the silhouette inside the shared skin budget', () => {
  const group = new Group();
  const skins = (['rifle', 'marksman', 'gunner', 'medic'] as const).map(kind => {
    const { root } = makeSaathi('#f1c40f', undefined, kind);
    group.add(root);
    const skin = root.getObjectByName('uniform');
    assert.ok(skin instanceof SkinnedMesh);
    assert.equal(root.children.filter(x => x instanceof SkinnedMesh).length, 1);
    return skin;
  });
  assert.equal(new Set(skins.map(skin => skin.geometry)).size, 4);
  assert.equal(new Set(skins.map(skin => skin.material)).size, 1);
  const budget = skins[0]!.geometry.index!.count;
  assert.ok(skins.slice(1).every(skin => skin.geometry.index!.count <= budget));
  release(group);
});

test('saathi presence: a volley turns toward a visible nearby contact only', () => {
  function pivot(hidden: boolean): number {
    const { world, ally, squad, actor } = rehearsal();
    const before = actor.rotation.y;
    const position = { x: ally.pos.x + 120, y: ally.pos.y };
    spawn(world, 'sipahi', position, 0, false);
    if (hidden) {
      world.m = { ...world.m, modifiers: { ...world.m.modifiers, night: { vision: 50, flareEvery: 8, flareFor: 1 } } };
    }
    ally.cd = .45;
    world.tick = 1;
    const state = JSON.stringify(world);
    squad.update(world);
    assert.equal(JSON.stringify(world), state);
    const change = actor.rotation.y - before;
    release(squad.root);
    return change;
  }
  assert.ok(Math.abs(pivot(false)) > .25);
  assert.ok(Math.abs(pivot(true)) < .001);
});
