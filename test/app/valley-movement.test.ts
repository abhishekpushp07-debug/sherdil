import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Group, Mesh, Vector3 } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { screenPoint } from '../../src/render/valley/camera.ts';
import { performer, playerView } from '../../src/render/valley/movement.ts';
import type { TravelPose } from '../../src/render/valley/soldier-motion.ts';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

test('valley motion follows live travel without modifying the player or drifting on pause', () => {
  const w = createWorld(missionById(2), 7, expectedLoadout(2));
  const view = playerView();
  view.update(w);
  const start = screenPoint(view.camera, w.p.pos);
  const z = view.root.position.z;
  for (let i = 0; i < 20; i++) {
    step(w, { mx: 0, my: -1, pick: -1 });
    view.update(w);
  }
  assert.ok(view.root.position.z < z - 1);
  assert.equal(view.root.position.z, w.p.pos.y / 20);
  const end = screenPoint(view.camera, w.p.pos);
  assert.ok(start && end && Math.hypot(end.x - start.x, end.y - start.y) < 1e-6);
  const before = structuredClone(w);
  const pose = () => view.root.getObjectsByProperty('type', 'Bone').map(b => b.rotation.toArray());
  const held = pose();
  assert.ok(held.length > 10);
  view.update(w);
  assert.deepEqual(pose(), held);
  assert.deepEqual(w, before);
});

test('valley motion separates retry, recoil, carrying, travel, stopping and a new pooled occupant', () => {
  const frames: [number, number, number, boolean][] = [];
  const actor = performer({ root: new Group(), pose: (time, run, recoil, carrying) => { frames.push([time, run, recoil, carrying]); }, dispose() {} });
  const north = -Math.PI / 2;
  actor.place(0, { x: 0, y: 0 }, north, 0.1);
  actor.place(3, { x: 15, y: 0 }, north, 0.1, false, true);
  assert.ok(frames[1]![1] > 0.9 && frames[1]![2] === 0);
  assert.equal(actor.root.rotation.y, north);
  actor.place(7, { x: 15, y: 0 }, north, 0.6, true);
  assert.deepEqual(frames[2]!.slice(1), [0, 1, true]);
  actor.place(7, { x: 15, y: 0 }, north, 0.6);
  assert.equal(frames.length, 3);
  actor.reset();
  actor.place(7, { x: 700, y: 320 }, north, 0);
  assert.deepEqual(frames[3]!.slice(1), [0, 0, false]);
});

test('valley motion keeps planted feet steady while aiming across sideways and backward travel', () => {
  for (const delta of [{ x: 5, y: 0 }, { x: 0, y: 5 }]) {
    const figure = makeSoldier('hero');
    const actor = performer(figure);
    const hips = figure.root.getObjectByName('hips')!;
    const feet = ['left.foot', 'right.foot'].map((name) => figure.root.getObjectByName(name)!);
    const before = feet.map(() => new Vector3());
    const after = feet.map(() => new Vector3());
    let contacts = 0;
    let drift = 0;
    for (let tick = 0; tick < 64; tick++) {
      actor.place(tick, { x: tick * delta.x, y: tick * delta.y }, -Math.PI / 2, tick % 8 ? 0.2 : 0.6, false, true);
      assert.ok(Math.abs(actor.root.rotation.y) < 0.001);
      assert.ok(hips.position.y > 0.78, 'cross-steps should not force the hips into a crouch');
      for (const [i, foot] of feet.entries()) {
        const start = before[i]!;
        const end = foot.getWorldPosition(after[i]!);
        assert.ok(end.y >= 0.079);
        if (tick > 10 && start.y <= 0.08001 && end.y <= 0.08001) {
          contacts++;
          drift += Math.hypot(end.x - start.x, end.z - start.z);
        }
        start.copy(end);
      }
    }
    assert.ok(contacts >= 12);
    assert.ok(drift / contacts < 0.024, `mean planted drift ${drift / contacts} m`);
    figure.dispose();
  }
});

test('valley motion blends a reversal and stops advancing the step phase at rest', () => {
  const frames: TravelPose[] = [];
  const actor = performer({ root: new Group(), pose: (_time, _run, _kick, _carry, gait) => {
    if (gait) frames.push({ ...gait });
  }, dispose() {} });
  const place = (tick: number, x: number) => actor.place(tick, { x, y: 0 }, -Math.PI / 2, tick ? 0.2 : 0.6, false, true);
  place(0, 0);
  place(1, 5);
  place(2, 10);
  place(3, 5);
  const east = frames[2]!;
  const reversal = frames[3]!;
  assert.equal(east.x, 1);
  assert.ok(reversal.x > -0.4 && reversal.x < 0.5);
  assert.ok(reversal.phase > east.phase);

  place(4, 5);
  assert.equal(frames[4]!.phase, reversal.phase);
  assert.ok(frames[4]!.blend < reversal.blend);
  place(20, 5);
  assert.equal(frames[5]!.phase, reversal.phase);
  assert.equal(frames[5]!.blend, 0);

  actor.reset();
  place(20, 700);
  assert.equal(frames[6]!.phase, 0);
  assert.equal(frames[6]!.blend, 0);
});

test('valley motion rolls off a planted toe and gathers the heel before a bent-knee landing', () => {
  const hero = makeSoldier('hero');
  let gait: TravelPose | undefined;
  const actor = performer({ ...hero, pose(_t, _run, _kick, _carry, travel) { gait = travel; } });
  for (let tick = 0; tick < 64; tick++) {
    actor.place(tick, { x: 0, y: -5 * tick }, -Math.PI / 2, 0, false, true);
  }
  assert.ok(gait);
  const point = (joint: string, y = 0, z = 0) => hero.root.getObjectByName('right.' + joint)!
    .localToWorld(new Vector3(0, y, z));
  let planted: Vector3 | undefined;
  let minBend = Math.PI, reach = 0, low = 1, high = 0, push = 0, lift = 0, peak = 0;
  for (let step = 0; step <= 200; step++) {
    gait.phase = step / 200;
    hero.root.position.z = -gait.phase * gait.cycleLength;
    hero.pose(0, 1, 0, false, gait);
    const hip = point('thigh'), knee = point('shin'), ankle = point('foot');
    const toe = point('foot', -0.08, -0.216), heel = point('foot', -0.08, 0.086);
    assert.ok(toe.y >= -1e-8 && heel.y >= -1e-8);
    if (gait.phase <= gait.stance) {
      planted ??= toe;
      assert.ok(toe.distanceTo(planted) < 1e-6);
      push = Math.max(push, heel.y);
    }
    reach = Math.max(reach, hip.z - ankle.z);
    low = Math.min(low, hip.y);
    high = Math.max(high, hip.y);
    minBend = Math.min(minBend, knee.clone().sub(hip).angleTo(ankle.clone().sub(knee)));
    if (ankle.y > lift) {
      lift = ankle.y;
      peak = gait.phase;
    }
  }
  assert.ok(push > 0.12, 'the heel should rise before toe-off');
  assert.ok(peak > gait.stance && peak < 0.61 && lift > 0.32, 'recover the heel early in flight');
  assert.ok(minBend > 0.24 && reach < 0.46, 'keep the leading knee soft and land closer to the hips');
  assert.ok(low > 0.79 && high - low < 0.085, 'avoid dropping the hips to reach the ground');
  hero.dispose();
});

test('valley motion: one muzzle flash follows the recoiling barrel after fire events drain', () => {
  const w = createWorld(missionById(1), 1999, expectedLoadout(1));
  const view = playerView(), reduced = playerView(true);
  const barrel = view.root.getObjectByName('rifle')!;
  const flash = view.root.getObjectByName('INSAS flash');
  assert.ok(flash instanceof Mesh && !flash.visible && !flash.castShadow);
  assert.equal(flash.parent, barrel);
  assert.equal(reduced.root.getObjectByName('INSAS flash'), undefined);
  let shots = 0, secondary = 0, polls = 0;
  for (let i = 0; i < 35; i++) {
    if (i === 2) {
      spawn(w, 'bhaari', { x: w.p.pos.x - 310, y: w.p.pos.y - 30 }, 0, false);
      w.p.weapons.lmg = 1;
    }
    step(w, { mx: i < 10 ? -1 : 0, my: 0, pick: -1 });
    const firing = w.events.some(e => e.type === 'fire' && e.weapon === 'insas');
    if (firing) shots++;
    else if (w.events.some(e => e.type === 'fire')) secondary++;
    if (w.p.cd.insas === .1) polls++;
    w.events = [];
    const before = structuredClone(w);
    for (let redraw = 0; redraw < 2; redraw++) {
      view.update(w);
      reduced.update(w);
      assert.equal(flash.visible, firing);
      if (firing) {
        const tip = barrel.localToWorld(new Vector3(0, 0, -.862));
        assert.ok(tip.distanceTo(flash.getWorldPosition(new Vector3())) < 1e-8);
      }
    }
    assert.deepEqual(w, before);
  }
  assert.ok(shots >= 2 && secondary && polls);
});
