import { establish } from '../../src/render/valley/portrait.ts';
import { createCanvas } from '@napi-rs/canvas';
import { chowki } from '../../src/render/valley/chowki.ts';
import { release } from '../../src/render/valley/release.ts';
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
  const chest = root.getObjectByName('chest')!;
  const elbow = chest.worldToLocal(point(root,'right.forearm'));
  const shoulder = chest.worldToLocal(point(root,'right.upperArm'));
  assert.ok(elbow.y < shoulder.y - .055, 'keep the elbow below shoulder level');
  const ear = point(root,'head',.17,.09,-.01);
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

test('radio: Chowki turn keeps both wrists joined and clears the fitting view', () => {
  const atlas = Object.assign(createCanvas(48,32),{ naturalWidth:48, naturalHeight:32 });
  Object.defineProperty(globalThis,'document',{ configurable:true, value:{ createElement: () => createCanvas(16,16) } });
  try {
    const pose = chowki(atlas as unknown as HTMLImageElement);
    const scene = pose.scene;
    const stock = scene.getObjectByName('right.grip')!.position.clone();
    for (let i=0; i<=180; ++i) {
      pose.advance(i/60, i*Math.PI/240);
      connected(scene);
      if (i>=61 && i<=118) atEar(scene);
    }
    for (const time of [1.4,24.3,25.71,0,4]) {
      pose.advance(time,1);
      pose.advance(time,1,false);
      connected(scene);
      assert.deepEqual(scene.getObjectByName('right.grip')!.position, stock);
    }
    pose.dispose();
    release(scene);
  } finally {
    Reflect.deleteProperty(globalThis,'document');
  }
});

test('radio: the opening shot reaches the receiver and settles even after a time jump', () => {
  const shot = establish({} as HTMLImageElement);
  const root = shot.figure.root;
  const grip = root.getObjectByName('right.grip')!;
  const stock = grip.position.clone();
  shot.advance(0);
  const initial = point(root,'rifle',0,0,-.8).y;
  let elbow = point(root,'right.forearm');
  for (let i=0; i<=195; ++i) {
    shot.advance(i/60);
    connected(root);
    if (i>=56 && i<=112) {
      atEar(root);
      assert.ok(point(root,'rifle',0,0,-.8).y < initial-.18);
    }
    const next = point(root,'right.forearm');
    if (i) assert.ok(elbow.distanceTo(next)<.04, 'elbow jump at frame '+i);
    elbow = next;
  }
  shot.advance(1.5);
  assert.equal(shot.advance(Infinity),false);
  connected(root);
  assert.deepEqual(grip.position,stock);
  assert.equal(grip.quaternion.w,1);
  release(shot.scene);
});
