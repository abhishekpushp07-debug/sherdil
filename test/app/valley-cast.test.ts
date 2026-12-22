import assert from 'node:assert/strict';
import { test } from 'node:test';
import { InstancedMesh, Matrix4, Vector3 } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import { cast } from '../../src/render/valley/cast.ts';
const world = (id: number) => createWorld(missionById(id), 11, expectedLoadout(id));

test('valley cast tracks world identities, hides casualties and recycles only matching actors', () => {
  const w = world(1);
  const crowd = cast();
  const a = spawn(w, 'sipahi', { x: 600, y: 940 }, 0, false);
  const b = spawn(w, 'bhaari', { x: 700, y: 860 }, 1, false);
  w.saathi.push({ kind: 'medic', pos: { x: 720, y: 930 }, cd: 0 });
  const original = structuredClone(w);
  crowd.update(w);
  assert.deepEqual(w, original);
  const first = crowd.root.getObjectByName('foe-' + a.id)!;
  assert.equal(first.position.x, 30);
  assert.equal(crowd.root.getObjectByName('ally--1')!.position.x, 36);
  w.enemies.reverse();
  w.tick++;
  b.hp = 0;
  crowd.update(w);
  assert.equal(first, crowd.root.getObjectByName('foe-' + a.id));
  assert.equal(crowd.root.getObjectByName('heavy-' + b.id)?.visible, false);
  a.hp = 0;
  const c = spawn(w, 'tez', { x: 555, y: 940 }, 0, false);
  crowd.update(w);
  assert.equal(crowd.root.getObjectByName('foe-' + c.id), first);
  assert.equal(first.position.x, 555 / 20);
});

test('valley cast reveals actors only inside live night vision, including flare changes', () => {
  const w = world(12);
  const crowd = cast();
  const drone = spawn(w, 'drone', { x: w.p.pos.x, y: w.p.pos.y - 700 }, 0, false);
  const name = 'drone-' + drone.id;
  crowd.update(w);
  assert.equal(crowd.root.getObjectByName(name), undefined);
  w.goal.flare = 2;
  crowd.update(w);
  assert.equal(crowd.root.getObjectByName(name)?.visible, true);
  w.goal.flare = 0;
  crowd.update(w);
  assert.equal(crowd.root.getObjectByName(name)?.visible, false);
});

test('valley cast shows drone lights only while armed and within sight', () => {
  const w = world(12);
  const crowd = cast();
  const { x, y } = w.p.pos;
  const drone = spawn(w, 'drone', { x: x + 8, y: y - 60 }, 0, false);
  const distant = spawn(w, 'drone', { x, y: y - 700 }, 0, false);
  distant.aimT = 0.4;
  crowd.update(w);
  assert.equal(crowd.root.getObjectByName('drone-arming-lights'), undefined);

  drone.aimT = 0.4;
  crowd.update(w);
  const lights = crowd.root.getObjectByName('drone-arming-lights');
  assert.ok(lights instanceof InstancedMesh);
  assert.equal(lights.count, 1);
  const matrix = new Matrix4();
  for (const tick of [1, 9]) {
    w.tick = tick;
    crowd.update(w);
    assert.equal(lights.count, 1);
    lights.getMatrixAt(0, matrix);
    const center = new Vector3().setFromMatrixPosition(matrix);
    const actor = crowd.root.getObjectByName('drone-' + drone.id)!;
    assert.ok(Math.abs(center.x - actor.position.x) < 1e-5 && Math.abs(center.z - actor.position.z) < 1e-5);
    assert.ok(center.y - actor.position.y > 1.99 && center.y - actor.position.y < 2.02);
  }
  drone.hp = 0;
  w.goal.flare = 1;
  crowd.update(w);
  assert.equal(lights.count, 1);
  w.goal.flare = 0;
  crowd.update(w);
  assert.equal(lights.count, 0);
  const unarmed = spawn(w, 'drone', { x, y: y - 40 }, 0, false);
  crowd.update(w);
  assert.equal(lights.count, 0);
  unarmed.aimT = 0.4;
  crowd.update(w);
  assert.equal(lights.count, 1);
  unarmed.aimT = 0;
  crowd.update(w);
  assert.equal(lights.count, 0);
  assert.equal(crowd.root.getObjectByName('drone-arming-lights'), lights);
});

test('valley cast keeps aim steady while ally and foe feet follow sideways or backward travel', () => {
  const w = world(1);
  const crowd = cast();
  const ally = { kind: 'rifle' as const, pos: { x: 700, y: 930 }, cd: 0 };
  w.saathi.push(ally);
  w.tick = 1;
  const sniper = spawn(w, 'sniper', { x: 530, y: 920 }, Math.PI / 2, false);
  const aim = { x: sniper.pos.x, y: sniper.pos.y - 100 };
  sniper.aimAt = aim;
  crowd.update(w);

  const actors = [crowd.root.getObjectByName('ally--1')!, crowd.root.getObjectByName('foe-' + sniper.id)!];
  const tracks = actors.map((actor) => ({
    contacts: 0, slip: 0,
    feet: ['left.foot', 'right.foot'].map((name) => ({
      bone: actor.getObjectByName(name)!, before: new Vector3(), after: new Vector3(),
    })),
  }));
  for (let tick = 0; tick < 52; tick++) {
    w.tick++;
    ally.pos.x += 5;
    sniper.pos.y += 55 / 30;
    crowd.update(w);
    for (const [index, actor] of actors.entries()) {
      assert.ok(Math.abs(actor.rotation.y) < 1e-6);
      const track = tracks[index]!;
      for (const { bone, before, after } of track.feet) {
        bone.getWorldPosition(after);
        if (tick > 10 && before.y <= 0.08001 && after.y <= 0.08001) {
          track.contacts++;
          track.slip += Math.hypot(after.x - before.x, after.z - before.z);
        }
        before.copy(after);
      }
    }
  }

  for (const { contacts, slip } of tracks) {
    assert.ok(contacts >= 10);
    assert.ok(slip / contacts < 0.024, `mean planted-foot drift ${slip / contacts} m`);
  }
  assert.equal(actors[1]!.getObjectByName('uniform')?.visible, true);
  assert.equal(sniper.aimAt, aim);
  assert.equal(sniper.face, Math.PI / 2);
});

test('valley cast: reassigned foot soldiers shed their old silhouette', () => {
  const w = world(1), crowd = cast();
  const actor = (kind: 'sipahi' | 'sniper') => {
    w.enemies.length = 0;
    const e = spawn(w, kind, { x: 600, y: 940 }, 0, false);
    w.tick++;
    crowd.update(w);
    const root = crowd.root.getObjectByName('foe-' + e.id)!;
    const current = root.getObjectByName('uniform')!;
    assert.ok(current.visible);
    return { root, current };
  };
  const ordinary = actor('sipahi');
  const ranged = actor('sniper');
  assert.equal(ordinary.root, ranged.root);
  assert.notEqual(ordinary.current, ranged.current);
  assert.equal(ordinary.current.visible, false);
  assert.equal(actor('sipahi').current, ordinary.current);
  assert.equal(ranged.current.visible, false);
});
