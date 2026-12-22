import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh, Vector3 } from 'three';
import { applyStance } from '../../src/render/field2/stance.ts';
import { makePlayerSoldier } from '../../src/render/valley/soldier.ts';

test('stance: the model lowers for crouch and prone', () => {
  const figure = makePlayerSoldier();
  const { root } = figure;
  const bone = (name: string) => root.getObjectByName(name)!;
  const uniform = bone('uniform');
  assert.ok(uniform instanceof SkinnedMesh);
  const mesh = uniform;
  const point = new Vector3();
  function sample() {
    root.updateMatrixWorld(true);
    const y = (name: string) => bone(name).getWorldPosition(point).y;
    const attr = mesh.geometry.attributes;
    let min = Infinity;
    let lowBone = '';
    const soles = [Infinity, Infinity];
    const arms = [Infinity, Infinity];
    for (let i = 0; i < attr.position!.count; i++) {
      const height = mesh.getVertexPosition(i, point).y;
      const name = mesh.skeleton.bones[attr.skinIndex!.getX(i)]!.name;
      if (height < min) { min = height; lowBone = name; }
      if (name === 'left.foot') soles[0] = Math.min(soles[0]!, height);
      if (name === 'right.foot') soles[1] = Math.min(soles[1]!, height);
      if (name === 'left.upperArm') arms[0] = Math.min(arms[0]!, height);
      if (name === 'right.upperArm') arms[1] = Math.min(arms[1]!, height);
    }
    const muzzle = bone('rifle').localToWorld(new Vector3(0, 0, -0.91));
    const grips = ['left', 'right'].map(side => {
      const hand = bone(side + '.forearm').localToWorld(new Vector3(0, -0.308, 0));
      return hand.distanceTo(bone(side + '.grip').getWorldPosition(point));
    });
    return { head: y('head'), min, lowBone, soles, arms, muzzle: muzzle.y, grips };
  }
  try {
    figure.pose(0, 0, 0, false);
    const start = sample();
    assert.ok(start.head >= 1.35 && start.head <= 1.6);
    const legs = ['left.shin', 'right.shin', 'left.foot', 'right.foot'].map(bone);
    const initial = legs.map(leg => leg.getWorldPosition(new Vector3()));
    applyStance(root, 0.00001, 0);
    for (const [i, leg] of legs.entries()) {
      assert.ok(leg.getWorldPosition(point).distanceTo(initial[i]!) < 0.00001, leg.name);
    }
    for (const [from, to] of [[0, 1], [1, 2], [0, 2]] as const) {
      let previous = Infinity;
      for (let i = 0; i <= 20; i++) {
        const t = i / 20;
        figure.pose(0, 0, 0, false);
        applyStance(root, from === 1 ? 1 - t : to === 1 ? t : 0, to === 2 ? t : 0);
        const pose = sample();
        assert.ok(pose.head <= previous);
        previous = pose.head;
        assert.ok(pose.soles.every(h => h >= -0.001 && h < 0.01));
        assert.ok(pose.min >= -0.001, `${pose.lowBone} is below ground at blend step ${i}`);
        assert.ok(pose.grips.every(d => d < 0.03));
        assert.ok(pose.muzzle > 0.1);
        if (to === 2 && i === 20) assert.ok(pose.arms[1]! < 0.05);
      }
      assert.ok(previous < (to === 1 ? 1.15 : 0.5));
    }
    figure.pose(0, 0, 0, false);
    applyStance(root, 0, 0);
    assert.deepEqual(sample(), start);
  } finally {
    figure.dispose();
  }
});
