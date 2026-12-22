import { cast } from '../../src/render/valley/cast.ts';
import { createWorld } from '../../src/core/sim.ts';
import { spawn } from '../../src/core/foes.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh, Vector3 } from 'three';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

function uniform(actor: ReturnType<typeof makeSoldier>) {
  const mesh = actor.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  return mesh;
}

function front(actor: ReturnType<typeof makeSoldier>) {
  const mesh = uniform(actor);
  const bone = mesh.skeleton.bones.findIndex(b => b.name === 'rifle');
  assert.ok(bone >= 0);
  const position = mesh.geometry.getAttribute('position');
  const skin = mesh.geometry.getAttribute('skinIndex');
  let reach = 0;
  for (let i = 0; i < position.count; i++) {
    if (skin.getX(i) === bone) reach = Math.max(reach, -position.getZ(i) - .107);
  }
  return reach;
}

test('valley: short rifle reads differently in silhouette without shifting either wrist', () => {
  const plain = makeSoldier('foe');
  const reach = front(plain);
  assert.ok(reach > .68 && reach < .71);
  assert.ok(front(makeSoldier('heavy')) - reach > .15);
  assert.ok(front(makeSoldier('hero')) > .85);
  const mesh = uniform(plain);
  assert.ok(mesh.geometry.index!.count / 3 <= 3440);
  for (const run of [0, .4, 1]) {
    plain.pose(.21, run, 0, false);
    plain.root.updateMatrixWorld(true);
    for (const side of ['left', 'right']) {
      const wrist = plain.root.getObjectByName(side + '.forearm')!.localToWorld(new Vector3(0, -.308, 0));
      const grip = plain.root.getObjectByName(side + '.grip')!.getWorldPosition(new Vector3());
      assert.ok(wrist.distanceTo(grip) < .001);
    }
  }
});

test('valley: reissued marksman skin keeps the original skeleton and one visible mesh', () => {
  const figure = makeSoldier('foe');
  const base = uniform(figure);
  figure.pose(.8, 1, 0, false);
  figure.root.position.set(22, 0, 31);
  figure.root.updateMatrixWorld(true);
  figure.issue('sniper');
  const scoped = uniform(figure);
  assert.ok(front(figure) > 1.15);
  assert.equal(base.skeleton, scoped.skeleton);
  assert.ok(scoped.geometry.index!.count / 3 <= 3440);
  assert.equal(base.visible, false);
  assert.equal(scoped.visible, true);
  const other = makeSoldier('foe');
  other.issue('sniper');
  assert.equal(uniform(other).geometry, scoped.geometry);
  assert.notEqual(uniform(other).skeleton, scoped.skeleton);
  figure.issue('sipahi');
  assert.equal(uniform(figure), base);
  assert.equal(scoped.visible, false);
  assert.equal(base.visible, true);
});

test('valley: runner has no rifle and pumps opposite hands through a complete stride', () => {
  const actor = makeSoldier('foe');
  const original = uniform(actor);
  const grip = (side: string) => actor.root.getObjectByName(side + '.grip')!;
  const standard = [grip('left').position.clone(), grip('right').position.clone()];
  actor.issue('tez');
  assert.equal(front(actor), 0);
  assert.ok(uniform(actor).geometry.index!.count / 3 <= 3440);
  const samples: number[] = [];
  for (let i = 0; i <= 40; i++) {
    const t = .54 * i / 40;
    actor.pose(t, 1, 0, false);
    actor.root.updateMatrixWorld(true);
    samples.push(grip('left').position.z);
    for (const side of ['left', 'right']) {
      const wrist = actor.root.getObjectByName(side + '.forearm')!.localToWorld(new Vector3(0, -.308, 0));
      const target = grip(side).getWorldPosition(new Vector3());
      assert.ok(wrist.distanceTo(target) < .001, side + ' grip separated on sample ' + i);
    }
  }
  assert.ok(Math.max(...samples) - Math.min(...samples) > .27);
  assert.ok(Math.abs(samples[40]! - samples[0]!) < 1e-6);
  actor.issue('sipahi');
  actor.pose(.2, 1, 0, false);
  assert.deepEqual([grip('left').position, grip('right').position], standard);
  assert.equal(uniform(actor), original);
});

test('valley: runner is slim and returns to adult infantry proportions on reassignment', () => {
  const w = createWorld(missionById(1), 13, expectedLoadout(1));
  const actors = cast();
  const fast = spawn(w, 'tez', { x: 555, y: 933 }, 0, false);
  actors.update(w);
  const body = actors.root.getObjectByName('foe-' + fast.id)!;
  assert.ok(body.scale.x < body.scale.y && body.scale.y >= .93);
  fast.hp = 0;
  const foot = spawn(w, 'sipahi', { x: 552, y: 934 }, 0, false);
  w.tick++;
  actors.update(w);
  assert.equal(body, actors.root.getObjectByName('foe-' + foot.id));
  assert.deepEqual(body.scale.toArray(), [1, 1, 1]);
});

test('valley: runner free hand advances with the opposite boot in live travel', () => {
  const w = createWorld(missionById(1), 19, expectedLoadout(1));
  const actor = spawn(w, 'tez', { x: 630, y: 1400 }, -Math.PI / 2, false);
  const actors = cast();
  const samples: [number, number][] = [];
  for (w.tick = 0; w.tick <= 130; w.tick++) {
    actor.pos.y -= 118 / 30;
    actors.update(w);
    if (w.tick < 30) continue;
    const body = actors.root.getObjectByName('foe-' + actor.id)!;
    const depth = (name: string) => body.worldToLocal(body.getObjectByName(name)!.getWorldPosition(new Vector3())).z;
    samples.push([depth('right.foot') - depth('left.foot'), depth('left.grip')]);
  }
  // The hand follows the forward leg in depth even when the whole rig leans.
  const avg = samples.reduce((sum, [, hand]) => sum + hand, 0) / samples.length;
  const separated = samples.filter(([feet]) => Math.abs(feet) > .4);
  assert.ok(separated.length > 40);
  const matched = separated.filter(([feet, hand]) => (hand - avg) * feet > 0);
  assert.ok(matched.length >= separated.length * .95, matched.length + '/' + separated.length);
});
