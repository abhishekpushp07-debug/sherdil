import assert from 'node:assert/strict';
import { test } from 'node:test';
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
