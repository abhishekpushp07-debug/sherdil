import assert from 'node:assert/strict';
import { test } from 'node:test';
import { type Object3D, Vector3 } from 'three';
import { soldierPoint } from '../../src/app/endings.ts';
import { summit } from '../../src/render/valley/summit.ts';
import { snowLine } from '../../src/render/valley/summit-land.ts';

function patrol() {
  const shot = summit({} as HTMLImageElement);
  const actors = shot.scene.children.filter(child => child.getObjectByName('hips'));
  assert.equal(actors.length, 4);
  const at = (t: number) => { shot.advance(t); shot.scene.updateMatrixWorld(true); };
  shot.camera.updateMatrixWorld();
  return { camera: shot.camera, actors, hero: actors[3]!, at, staff: shot.scene.getObjectByName('Upright mast')! };
}
function point(joint: Object3D, x: number, y: number, z: number) {
  return new Vector3(x, y, z).applyMatrix4(joint.matrixWorld);
}

test('summit contact: right fingers and thumb meet the staff while both wrists stay connected', () => {
  const { hero, actors, at, staff } = patrol();
  const glove = hero.getObjectByName('right.grip')!;
  at(0);
  const hold = glove.position.clone();
  for (let tick = 185; tick <= 302; tick++) {
    at(tick / 60);
    for (const actor of actors) for (const side of ['left','right']) {
      const wrist = point(actor.getObjectByName(side+'.forearm')!, 0, -.308, 0);
      const palm = point(actor.getObjectByName(side+'.grip')!, 0, 0, 0);
      assert.ok(wrist.distanceTo(palm) < 1e-6);
    }
    if (tick < 207 || tick > 270) continue;
    // Sample the four glove ridges and thumb where they curl around the tapered pole.
    const gap = (p: Vector3, radius: number) => {
      assert.ok(p.y > 0 && p.y < staff.scale.y);
      return Math.hypot(p.x, p.z) - (.032 - .010 * p.y / staff.scale.y) - radius;
    };
    for (let i = 0; i < 4; i++) {
      assert.ok(Math.abs(gap(point(glove,.029,.031-.019*i,-.038),.011)) < .004);
    }
    assert.ok(Math.abs(gap(point(glove,.04,.014,-.02),.016)) < .004);
    assert.ok(gap(point(glove,0,0,0),.042) > 0);
  }
  for (const t of [8, 3.9, 0]) {
    at(t);
    if (t !== 3.9) {
      assert.ok(glove.quaternion.w === 1);
      assert.ok(glove.position.distanceTo(hold) < 1e-6);
    }
  }
});

test('summit contact: ascending boots clear the slope and rest on both sides of the crest', () => {
  const { actors, hero, camera, at } = patrol();
  const contacts = new Map<string, Vector3>();
  const poses: number[][] = [];
  for (let tick = 0; tick <= 210; tick++) {
    at(tick / 60);
    const projected = point(hero,0,.016,0).project(camera);
    const station = soldierPoint(tick / 60);
    assert.ok(Math.abs((1 + projected.x) * 360 - station.x) < 1e-6);
    assert.ok(Math.abs((1 - projected.y) * 640 - station.y) < 1e-6);
    for (const actor of actors) {
      const clearance = ['left','right'].map(side => {
        const foot = actor.getObjectByName(side+'.foot')!;
        const gaps = [-.216, -.065, .086].map(z => {
          const p = point(foot, 0, -.08, z);
          return p.y - snowLine(p.z);
        });
        if (actor === hero) {
          const prior = contacts.get(side);
          if (gaps[0]! <= .001) {
            const toe = point(foot,0,-.08,-.216);
            if (prior) assert.ok(toe.distanceTo(prior) < .03, 'sliding toe at '+tick);
            contacts.set(side, toe);
          } else contacts.delete(side);
        }
        assert.ok(Math.min(...gaps) >= -.012, 'buried sole at '+tick);
        if (actor !== hero || tick >= 195) assert.ok(Math.max(...gaps) <= .006, 'floating heel at '+tick);
        return Math.min(...gaps);
      });
      assert.ok(Math.min(...clearance) <= .006, 'unsupported step at '+tick);
    }
    poses.push(point(hero.getObjectByName('left.foot')!,0,-.08,-.216).toArray());
  }
  for (const tick of [0, 162, 75, 200]) {
    at(tick / 60);
    const toe = point(hero.getObjectByName('left.foot')!,0,-.08,-.216);
    assert.deepEqual(toe.toArray(), poses[tick]);
  }
});
