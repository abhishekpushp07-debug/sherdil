import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Mesh } from 'three';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { fxNew } from '../../src/render/draw.ts';
import { makeEffects } from '../../src/render/valley/effects.ts';
import { METRE } from '../../src/render/valley/camera.ts';
import { release } from '../../src/render/valley/release.ts';

const mission = (id: number) => createWorld(missionById(id),1999,loadoutFor([],0));

test('valley shield: the last bunker removes the retained ground ring on the same tick', () => {
  for (const id of [10,20]) {
    const view = makeEffects(), fx = fxNew(false), world = mission(id);
    const boss = world.enemies.find(e => e.kind === 'boss')!;
    const bunkers = world.enemies.filter(e => e.kind === 'bunker');
    assert.ok(bunkers.length >= 2);
    world.p.pos = { x: boss.pos.x, y: boss.pos.y+160 };
    const before = structuredClone({world,fx});
    view.update(world,fx);
    const ring = view.root.getObjectByName('commander-shield');
    assert.ok(ring instanceof Mesh && ring.visible);
    assert.equal(ring.position.x,boss.pos.x/METRE);
    assert.equal(ring.position.z,boss.pos.y/METRE);
    assert.ok(ring.position.y > .018 && ring.position.y < .06);
    assert.ok(ring.material.depthTest && !ring.material.depthWrite);
    const positions = ring.geometry.getAttribute('position');
    const index = ring.geometry.index!;
    const sectors = new Set<number>();
    let inner = Infinity, outer = 0;
    for (let i = 0; i < index.count; i += 3) {
      let x = 0, z = 0;
      for (let j = 0; j < 3; j++) {
        const v = index.getX(i+j);
        const r = Math.hypot(positions.getX(v),positions.getZ(v))*METRE;
        assert.ok(Math.abs(positions.getY(v)) < 1e-6);
        inner = Math.min(inner,r);
        outer = Math.max(outer,r);
        x += positions.getX(v);
        z += positions.getZ(v);
      }
      sectors.add(Math.floor((Math.atan2(-z,x)/(2*Math.PI)+1)*44)%44);
    }
    assert.ok(Math.abs((inner+outer)/2 - ENEMIES.boss.radius - 12) < .0001);
    assert.ok(Math.abs(outer-inner-3) < .0001);
    assert.equal(sectors.size,22);
    for (const sector of sectors) assert.ok(!sectors.has((sector+1)%44));
    assert.deepEqual({world,fx},before);

    for (const bunker of bunkers.slice(1)) bunker.hp = 0;
    view.update(world,fx);
    assert.ok(ring.visible);
    bunkers[0]!.hp = 0;
    view.update(world,fx);
    assert.equal(world.tick,before.world.tick);
    assert.equal(ring.visible,false);
    bunkers[0]!.hp = 1;
    view.update(world,fx);
    assert.equal(view.root.getObjectByName(ring.name),ring);
    assert.ok(ring.visible);
    let disposed = 0;
    ring.geometry.addEventListener('dispose', () => disposed++);
    release(view.root);
    assert.equal(disposed,1);
  }
});

test('valley shield: follows the visible Commander only in an active boss mission', () => {
  const view = makeEffects(), fx = fxNew(false);
  const world = mission(20), ordinary = mission(1);
  view.update(ordinary,fx);
  assert.equal(view.root.getObjectByName('commander-shield'),undefined);
  const boss = world.enemies.find(e => e.kind === 'boss')!;
  boss.pos.y = 250;
  world.p.pos = { x: boss.pos.x, y: boss.pos.y+2200 };
  view.update(world,fx);
  const ring = view.root.getObjectByName('commander-shield');
  assert.ok(ring instanceof Mesh && ring.visible);
  boss.pos.y--;
  view.update(world,fx);
  assert.equal(ring.visible,false);
  boss.pos.x += 50;
  boss.pos.y += 2000;
  view.update(world,fx);
  assert.ok(ring.visible);
  assert.equal(ring.position.x,boss.pos.x/METRE);
  assert.equal(ring.position.z,boss.pos.y/METRE);
  const dark = {
    ...world, m: { ...world.m, modifiers: mission(12).m.modifiers },
    p: { ...world.p, pos: { x: boss.pos.x, y: boss.pos.y + 300 } },
  };
  view.update(dark,fx);
  assert.equal(ring.visible,false);
  dark.p.reveal = 1;
  view.update(dark,fx);
  assert.equal(ring.visible,true);
  view.update(ordinary,fx);
  assert.equal(ring.visible,false);
  view.update(world,fx);
  assert.equal(ring.visible,true);
  boss.hp = 0;
  view.update(world,fx);
  assert.equal(ring.visible,false);
  boss.hp = 1;
  view.update(world,fx);
  assert.equal(ring.visible,true);
  world.status = 'lost';
  view.update(world,fx);
  assert.equal(ring.visible,false);
  release(view.root);
});
