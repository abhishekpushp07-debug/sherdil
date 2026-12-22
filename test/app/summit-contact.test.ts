import assert from 'node:assert/strict';
import { test } from 'node:test';
import { type Object3D, Vector3 } from 'three';
import { summit } from '../../src/render/valley/summit.ts';

function patrol() {
  const shot = summit({} as HTMLImageElement);
  const actors = shot.scene.children.filter(child => child.getObjectByName('hips'));
  assert.equal(actors.length, 4);
  const at = (t: number) => { shot.advance(t); shot.scene.updateMatrixWorld(true); };
  return { actors, hero: actors[3]!, at, staff: shot.scene.getObjectByName('Upright mast')! };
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
