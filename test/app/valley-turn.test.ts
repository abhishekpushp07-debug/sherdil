import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Vector3 } from 'three';
import { botInput } from '../../src/core/bot.ts';
import { spawn } from '../../src/core/foes.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { yaw } from '../../src/render/valley/camera.ts';
import { playerView } from '../../src/render/valley/movement.ts';

const change = (a: number, b: number) => Math.abs(Math.atan2(Math.sin(a-b), Math.cos(a-b)));

test('valley turn: night patrol keeps a steady pivot across reloads and reversals', () => {
  const w = createWorld(missionById(5), 1999, expectedLoadout(5));
  const { root, update } = playerView();
  const joint = (name: string) => root.getObjectByName(name)!;
  const vector = new Vector3(), grip = new Vector3();
  function direction(name: string) {
    vector.set(0,0,-1).transformDirection(joint(name).matrixWorld);
    return Math.atan2(-vector.x, -vector.z);
  }
  let pelvis = 0, chest = 0, hipTurn = 0, torsoTurn = 0, error = 0, shots = 0;
  while (w.tick < 1157) {
    while (w.status === 'choosing') step(w, botInput(w));
    assert.equal(w.status, 'playing');
    step(w, botInput(w));
    const fire = w.events.some(e => e.type === 'fire' && e.weapon === 'insas');
    w.events = [];
    update(w);
    if (w.tick < 899) continue;
    root.updateMatrixWorld(true);
    const torso = direction('chest');
    if (w.tick >= 900) {
      hipTurn = Math.max(hipTurn, change(root.rotation.y, pelvis));
      torsoTurn = Math.max(torsoTurn, change(torso, chest));
      if (fire) {
        shots++;
        error = Math.max(error, change(direction('rifle'), yaw(w.p.face)));
      }
      for (const side of ['left','right']) {
        const wrist = vector.set(0,-.308,0).applyMatrix4(joint(side+'.forearm').matrixWorld);
        assert.ok(wrist.distanceTo(grip.setFromMatrixPosition(joint(side+'.grip').matrixWorld)) < .001);
      }
    }
    pelvis = root.rotation.y;
    chest = torso;
  }
  assert.ok(shots >= 15);
  assert.ok(hipTurn < Math.PI / 4, String(hipTurn));
  assert.ok(torsoTurn < Math.PI * .41, String(torsoTurn));
  assert.ok(error < 1e-6, String(error));
});

test('valley turn: dark targets stay hidden and a backward seek restarts the pivot', () => {
  const w = createWorld(missionById(5), 1999, expectedLoadout(5));
  w.enemies = [];
  const target = spawn(w, 'bhaari', { x: w.p.pos.x + 380, y: w.p.pos.y }, 0, false);
  const actor = playerView();
  w.p.cd.insas = .1;
  actor.update(w);
  assert.equal(actor.root.rotation.y, 0);
  const initial = structuredClone(w);
  w.tick++;
  target.pos.x -= 300;
  actor.update(w);
  const first = actor.root.rotation.y;
  assert.ok(first < 0 && first > -Math.PI / 4);
  for (let i = 0; i < 8; i++) {
    w.tick++;
    actor.update(w);
  }
  actor.update(initial);
  assert.equal(actor.root.rotation.y, 0);
  w.tick = 1;
  actor.update(w);
  assert.equal(actor.root.rotation.y, first);
  const pose = actor.root.getObjectByName('chest')!.quaternion.clone();
  actor.update(w, true);
  assert.equal(actor.root.rotation.y, first);
  assert.ok(actor.root.getObjectByName('chest')!.quaternion.equals(pose));
});

test('valley turn: a sudden flanking shot keeps its bearing and wrist contact in both motion modes', () => {
  const w = createWorld(missionById(1), 1999, expectedLoadout(1));
  const views = [playerView(), playerView(true)];
  for (const view of views) view.update(w);
  spawn(w, 'bhaari', { x: w.p.pos.x + 100, y: w.p.pos.y + 260 }, 0, false);
  step(w, { mx: 1, my: 0, pick: -1 });
  assert.ok(w.events.some(event => event.type === 'fire' && event.weapon === 'insas'));
  w.events = [];
  const before = structuredClone(w);
  for (const view of views) {
    view.update(w);
    const point = (name: string, y = 0, z = 0) => view.root.getObjectByName(name)!.localToWorld(new Vector3(0,y,z));
    const barrel = point('rifle',0,-1).sub(point('rifle'));
    assert.ok(change(Math.atan2(-barrel.x,-barrel.z), yaw(w.p.face)) < 1e-6);
    for (const side of ['left','right']) {
      assert.ok(point(side+'.forearm',-.308).distanceTo(point(side+'.grip')) < .001);
    }
  }
  assert.deepEqual(w, before);
});

test('valley turn: both planted soles hold the ground along a curved run', () => {
  const w = createWorld(missionById(1), 1999, expectedLoadout(1));
  const view = playerView();
  const feet = ['left','right'].map(side => view.root.getObjectByName(side+'.foot')!);
  const old = [new Vector3(), new Vector3()];
  let plants = 0, worst = 0;
  for (w.tick = 0; w.tick < 125; w.tick++) {
    w.p.pos.x += 4*Math.sin(.08*w.tick);
    w.p.pos.y -= 4*Math.cos(.08*w.tick);
    view.update(w);
    for (const [i,foot] of feet.entries()) {
      const here = foot.localToWorld(new Vector3(0,-.08,-.065));
      const prev = old[i]!;
      if (w.tick > 12 && Math.abs(here.y) < 1e-6 && Math.abs(prev.y) < 1e-6) {
        plants++;
        worst = Math.max(worst, here.distanceTo(prev));
      }
      prev.copy(here);
    }
  }
  assert.ok(plants > 20);
  assert.ok(worst < 1e-6, 'sole drift ' + worst);
});
