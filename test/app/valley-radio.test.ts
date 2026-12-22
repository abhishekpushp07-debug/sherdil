import assert from 'node:assert/strict';
import { test } from 'node:test';
import { type Object3D, Vector3 } from 'three';
import { radioHand } from '../../src/render/valley/radio.ts';
import { makePlayerSoldier } from '../../src/render/valley/soldier.ts';

function point(root: Object3D, part: string, x=0, y=0, z=0) {
  return root.getObjectByName(part)!.localToWorld(new Vector3(x,y,z));
}
function connected(root: Object3D) {
  for (const side of ['right.', 'left.']) {
    const end = point(root,side+'forearm',0,-.308,0);
    assert.ok(end.distanceTo(point(root,side+'grip')) < 1e-6,side+' wrist');
  }
}
function atEar(root: Object3D) {
  const ear = point(root,'head',.169,.111,.008);
  assert.ok(ear.distanceTo(point(root,'right.grip')) < 1e-6);
}

test('radio: shoulder and hand follow a turning earpiece and return to the stock', () => {
  const { root, pose } = makePlayerSoldier();
  const radio = radioHand(root);
  const hand = root.getObjectByName('right.grip')!;
  const stock = hand.position.clone();
  for (let i=0; i<=200; ++i) {
    radio.reset();
    assert.deepEqual(hand.position,stock);
    assert.equal(hand.quaternion.w,1);
    pose(i/60,0,0,false);
    root.rotation.y = i*.02;
    root.getObjectByName('head')!.rotation.y -= i*.003;
    const amount = Math.min(1,i/70,(200-i)/70);
    radio.reach(amount);
    connected(root);
    if (amount === 1) atEar(root);
  }
});
