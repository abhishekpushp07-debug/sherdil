import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Vector3 } from 'three';
import { fireWeapons } from '../../src/core/combat.ts';
import { spawn } from '../../src/core/foes.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, revive, step } from '../../src/core/sim.ts';
import { makeSoldier } from '../../src/render/valley/soldier.ts';
import { performer, playerView } from '../../src/render/valley/movement.ts';
import { rescueView } from '../../src/render/valley/rescue.ts';
import type { TravelPose } from '../../src/render/valley/soldier-motion.ts';

const idle: TravelPose = { phase: 0, cycleLength: 0, stance: 0.53, x: 0, z: -1, blend: 0 };

function fixture() {
  const hero = makeSoldier('hero');
  const bone = (name: string) => hero.root.getObjectByName(name)!;
  const point = (name: string, y = 0, z = 0) => bone(name).localToWorld(new Vector3(0, y, z));
  const direction = (name: string) => point(name, 0, -1).sub(point(name)).normalize();
  function grips() {
    assert.ok(point('right.upperArm').distanceTo(point('rifle')) < 0.16);
    for (const side of ['left', 'right']) {
      assert.ok(point(side + '.forearm', -0.308).distanceTo(point(side + '.grip')) < 0.001);
    }
  }
  return { ...hero, bone, point, direction, grips };
}

test('valley stance: weighted idle breath and gaze keep both soles and the shouldered aim stable', () => {
  const { pose, point, direction, grips, dispose } = fixture();
  pose(0, 0, 0, false, idle);
  const left = point('left.foot'), right = point('right.foot');
  assert.ok(right.x - left.x > 0.34 && right.z - left.z > 0.25);
  const aim = direction('rifle'), muzzle = point('rifle', 0, -0.86);
  assert.ok(aim.z < -0.99);
  const pelvis: number[] = [], chest: number[] = [];
  let gaze = direction('head'), maxGaze = 0;
  for (let tick = 0; tick <= 240; tick++) {
    pose(tick / 30, 0, 0, false, idle);
    assert.ok(point('left.foot').distanceTo(left) < 1e-8);
    assert.ok(point('right.foot').distanceTo(right) < 1e-8);
    assert.ok(Math.abs(point('left.foot', -0.08).y) < 1e-8);
    assert.ok(Math.abs(point('right.foot', -0.08).y) < 1e-8);
    const hip = point('hips');
    assert.ok(hip.y > 0.89 && hip.y < 0.94);
    pelvis.push(hip.x);
    chest.push(point('chest').y);
    const look = direction('head');
    assert.ok(gaze.angleTo(look) < 0.004);
    maxGaze = Math.max(maxGaze, Math.abs(look.x));
    gaze = look;
    assert.ok(aim.angleTo(direction('rifle')) < 0.005);
    assert.ok(muzzle.distanceTo(point('rifle', 0, -0.86)) < 0.021);
    grips();
  }
  assert.ok(maxGaze > 0.01 && maxGaze < 0.07);
  assert.ok(Math.max(...pelvis) - Math.min(...pelvis) > 0.01);
  assert.ok(Math.max(...chest) - Math.min(...chest) > 0.006);
  dispose();
});

test('valley stance: starting and stopping preserve joint continuity and leave the portrait unchanged', () => {
  const { root, pose, point, direction, grips, dispose } = fixture();
  const snapshot = () => {
    root.updateMatrixWorld(true);
    return root.getObjectsByProperty('type', 'Bone').map(bone => bone.matrixWorld.toArray());
  };
  pose(2, 0, 0, false);
  const portrait = snapshot();
  pose(1, 0, 0, false, idle);
  const ready = snapshot();
  const travel = { ...idle, phase: 0.21, cycleLength: 1.5 };
  let gaze = direction('head'), muzzle = point('rifle', 0, -0.86);
  for (let frame = 1; frame <= 80; frame++) {
    const run = 1 - Math.abs(40 - frame) / 40;
    pose(1 + frame / 30, run, 0, false, { ...travel, blend: run });
    assert.ok(gaze.angleTo(direction('head')) < 0.015);
    assert.ok(muzzle.distanceTo(point('rifle', 0, -0.86)) < 0.04);
    gaze = direction('head');
    muzzle = point('rifle', 0, -0.86);
    grips();
  }
  pose(3, 0.8, 1, true, { ...travel, blend: 0.8 });
  grips();
  pose(1, 0, 0, false, idle);
  assert.deepEqual(snapshot(), ready);
  pose(2, 0, 0, false);
  assert.deepEqual(snapshot(), portrait);
  dispose();
});

test('valley stance: loaded rescue support stays fixed to the moving shoulders', () => {
  const { root, pose, bone, grips, dispose } = fixture();
  const rescue = rescueView(root);
  const person = { x: 0, y: 0 };
  for (const run of [0, 0.2, 0.6, 1, 0]) {
    pose(2, run, 0.5, true, { ...idle, cycleLength: 1.1, phase: 0.4, blend: run });
    rescue.update(person, true, 2);
    const hips = rescue.root.getObjectByName('hips')!.getWorldPosition(new Vector3());
    assert.ok(bone('chest').worldToLocal(hips).distanceTo(new Vector3(0.212, 0.613, 0.266)) < 1e-6);
    grips();
  }
  dispose();
});

test('valley stance: a full-speed start and stop keep the gaze and barrel on heading', () => {
  const hero = fixture();
  const driver = performer(hero);
  const degrees = Math.PI / 180;
  driver.place(0, { x: 0, y: 0 }, -Math.PI / 2, 0, false, true);
  let head = hero.direction('head'), barrel = hero.direction('rifle');
  for (let tick = 1; tick <= 44; tick++) {
    driver.place(tick, { x: 0, y: -5 * Math.min(20, tick) }, -Math.PI / 2, 0, false, true);
    const nextHead = hero.direction('head'), nextBarrel = hero.direction('rifle');
    assert.ok(nextHead.angleTo(head) < 1.5 * degrees);
    assert.ok(nextBarrel.angleTo(barrel) < 4 * degrees);
    head = nextHead;
    barrel = nextBarrel;
    hero.grips();
  }
  const guide = hero.point('rifle', 0, -0.86);
  driver.place(45, { x: 0, y: -100 }, -Math.PI / 2, 0.6, false, true);
  assert.ok(hero.point('rifle', 0, -0.86).y > guide.y + 0.1);
  hero.grips();
  hero.dispose();
});

test('valley lookout: quiet first mission checks both sides with planted feet and a steady barrel', () => {
  const w = createWorld(missionById(1), 1999, expectedLoadout(1));
  const player = playerView(), reduced = playerView(true);
  const point = (name: string, y = 0, z = 0) => player.root.getObjectByName(name)!.localToWorld(new Vector3(0, y, z));
  const facing = (name: string) => point(name, 0, -1).sub(point(name)).normalize();
  const still = () => {
    reduced.root.updateMatrixWorld(true);
    return reduced.root.getObjectsByProperty('type', 'Bone').map(b => b.matrixWorld.toArray());
  };
  player.update(w);
  reduced.update(w);
  const rest = still(), aim = facing('rifle');
  const left = point('left.foot'), right = point('right.foot');
  let prior = facing('head'), min = 0, max = 0;
  for (let i = 0; i < 195; i++) {
    step(w, { mx: 0, my: 0, pick: -1 });
    player.update(w);
    reduced.update(w);
    assert.deepEqual(still(), rest);
    assert.ok(point('left.foot').distanceTo(left) < 1e-8);
    assert.ok(point('right.foot').distanceTo(right) < 1e-8);
    for (const side of ['left', 'right']) {
      assert.ok(point(side + '.forearm', -.308).distanceTo(point(side + '.grip')) < .001);
    }
    const look = facing('head');
    min = Math.min(min, look.x);
    max = Math.max(max, look.x);
    assert.ok(look.angleTo(prior) < .05 && Math.abs(look.x) < .4);
    assert.ok(aim.angleTo(facing('rifle')) < .01);
    prior = look;
  }
  assert.ok(min < -.15 && max > .22);
});

test('valley lookout: firing or movement brings the head back to aim', () => {
  for (const action of ['fire', 'secondary', 'move']) {
    const w = createWorld(missionById(1), 1999, expectedLoadout(1));
    const player = playerView();
    const head = player.root.getObjectByName('head')!;
    const look = () => head.localToWorld(new Vector3(0, 0, -1)).sub(head.getWorldPosition(new Vector3()));
    for (w.tick = 0; w.tick <= 15; w.tick++) player.update(w);
    assert.ok(look().x > .22);
    for (; w.tick <= 23; w.tick++) {
      if (action === 'fire') w.p.cd.insas = .42 - (w.tick - 16) / 30;
      else if (action === 'secondary') w.events = w.tick === 16 ? [{ type: 'fire', weapon: 'lmg' }] : [];
      else w.p.pos.y -= 5;
      const before = structuredClone(w);
      player.update(w);
      const now = look();
      player.update(w);
      assert.deepEqual(w, before);
      assert.deepEqual(look(), now);
    }
    assert.ok(Math.abs(look().x) < .06);
  }
});

test('valley lookout: drained secondary shots interrupt a glance without mistaking polls or orbit for fire', () => {
  for (const id of ['lmg', 'sniper', 'grenade', 'mortar', 'bofors'] as const) {
    const w = createWorld(missionById(1), 1999, expectedLoadout(1));
    const player = playerView();
    const head = player.root.getObjectByName('head')!;
    const gaze = () => head.localToWorld(new Vector3(0, 0, -1)).x - head.getWorldPosition(new Vector3()).x;
    w.p.weapons.bayonet = 1;
    w.p.weapons.grenade = 1;
    w.p.cd.sniper = 2; // Unequipped.
    for (w.tick = 0; w.tick <= 15; w.tick++) {
      fireWeapons(w);
      assert.equal(w.events.length, 0);
      player.update(w);
    }
    assert.ok(gaze() > .22);
    spawn(w, 'sipahi', { x: w.p.pos.x, y: w.p.pos.y - 200 }, 0, false);
    w.p.weapons.grenade = 0;
    w.p.weapons[id] = 1;
    w.p.cd.insas = .1;
    w.p.cd[id] = 0;
    fireWeapons(w);
    assert.ok(w.events.some(event => event.type === 'fire' && event.weapon === id));
    w.enemies.length = 0;
    w.events = []; // The shell already delivered effects and sound before drawing.
    for (w.tick++; w.tick <= 145; w.tick++) {
      fireWeapons(w);
      if (w.tick === 17) continue; // A frame may cover multiple ticks.
      player.update(w);
      if (w.tick === 24) assert.ok(Math.abs(gaze()) < .06, id);
    }
    assert.ok(gaze() < -.15, 'a long reload must not suppress the next quiet glance');
  }
});

test('valley stance: a health defeat plants both boots mid-stride and the revive eases up without losing aim', () => {
  const w = createWorld(missionById(1), 1999, expectedLoadout(1));
  const player = playerView();
  const point = (name: string, y = 0, z = 0) => player.root.getObjectByName(name)!.localToWorld(new Vector3(0, y, z));
  const facing = (name: string) => point(name, 0, -1).sub(point(name));
  const advance = (my: number) => {
    step(w, { mx: 0, my, pick: -1 });
    player.update(w);
  };
  player.update(w);
  for (let i = 0; i < 10; i++) advance(-1);
  w.p.hp = 0;
  advance(-1);
  assert.equal(w.status, 'lost');
  const left = point('left.foot'), right = point('right.foot');
  const barrel = facing('rifle');
  let height = point('hips').y;
  assert.ok(height > .55 && height < .69 && facing('head').y < -.4);
  assert.ok(barrel.z < -.99 && Math.abs(barrel.y) < .04);
  function planted() {
    assert.ok(point('left.foot').distanceTo(left) < 1e-8);
    assert.ok(point('right.foot').distanceTo(right) < 1e-8);
    assert.ok(facing('rifle').angleTo(barrel) < .01);
    for (const side of ['left', 'right']) {
      assert.ok(Math.abs(point(side + '.foot', -.08).y) < 1e-8);
      const shin = point(side + '.shin').sub(point(side + '.foot'));
      assert.ok(Math.atan2(-shin.z, shin.y) < .8, 'keep the knee over the planted boot');
      assert.ok(point(side + '.forearm', -.308).distanceTo(point(side + '.grip')) < .001);
    }
  }
  const before = structuredClone(w);
  player.update(w);
  assert.deepEqual(w, before);
  planted();
  assert.ok(revive(w));
  player.update(w);
  assert.equal(point('hips').y, height);
  for (let i = 0; i < 15; i++) {
    advance(0);
    planted();
    const next = point('hips').y;
    assert.ok(next > height && next - height < .033);
    height = next;
  }
  assert.ok(height > .89 && Math.abs(facing('head').y) < .05);
});

test('valley stance: reduced motion changes the held pose at once on same-tick defeat and revival', () => {
  const w = createWorld(missionById(1), 1999, expectedLoadout(1));
  const player = playerView(true);
  const hips = player.root.getObjectByName('hips')!;
  player.update(w);
  const standing = hips.position.y;
  w.status = 'lost';
  player.update(w);
  assert.equal(hips.position.y, standing);
  w.p.hp = 0;
  player.update(w);
  assert.ok(hips.position.y < .69);
  assert.ok(revive(w));
  player.update(w);
  assert.equal(hips.position.y, standing);
});
