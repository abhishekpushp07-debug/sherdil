import assert from 'node:assert/strict';
import { test } from 'node:test';
import { BufferAttribute, Mesh } from 'three';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { artilleryMotion } from '../../src/render/valley/artillery-motion.ts';
import { cast } from '../../src/render/valley/cast.ts';
import { makeArtillery } from '../../src/render/valley/object-machines.ts';
import { release } from '../../src/render/valley/release.ts';

test('artillery: the tube slides in its sleeve while the carriage and crew stay planted', () => {
  const gun = makeArtillery();
  const points = gun.geometry.getAttribute('position');
  assert.ok(points instanceof BufferAttribute);
  const before = points.array.slice();
  gun.recoil(1);
  let moved = 0;
  for (let i = 0; i < points.count; i++) {
    const x = before[i*3]!, y = before[i*3+1]!, z = before[i*3+2]!;
    assert.equal(points.getX(i), x);
    const dz: number = points.getZ(i) - z;
    const dy: number = points.getY(i) - y;
    if (dz === 0 && dy === 0) continue;
    moved++;
    assert.ok(Math.abs(x) <= .095 && y > .71 && z < -.48, 'only the barrel can move');
    assert.ok(dz > .14 && dz < .21 && Math.abs(dy + dz*.10/.67) < 1e-6, 'parallel to the bore');
  }
  assert.ok(moved > 300 && moved < 500);
  assert.equal(points.updateRanges.length, 1);
  assert.equal(points.updateRanges[0]!.count, moved*3);
  const peak = points.array.slice();
  gun.recoil(.4);
  gun.recoil(1);
  assert.deepEqual(points.array, peak);
  gun.recoil(0);
  assert.deepEqual(points.array, before);
  assert.equal(points.updateRanges.length, 1);
  release(gun);
});

const idle = { mx: 0, my: 0, pick: -1 };
function battery() {
  const world = createWorld(missionById(1), 9, loadoutFor([], 0));
  const gun = spawn(world, 'top', { x: world.p.pos.x, y: world.p.pos.y - 490 }, 0, false);
  gun.cd = 0;
  return { world, gun };
}

test('artillery: recoil follows a live hostile shell through pause, skipped frames and settling', () => {
  const { world, gun } = battery();
  const history: number[] = [];
  const motion = artilleryMotion(amount => history.push(amount));
  let delayed = 0;
  const slow = artilleryMotion(amount => delayed = amount);
  motion.update(world, gun);
  slow.update(world, gun);
  assert.equal(history.length, 0);
  for (let i = 0; i <= 10; i++) {
    step(world, idle);
    world.events = [];
    if (i === 0) assert.ok(world.blasts.some(b => b.tag === 'shell' && b.side === 'them'));
    const before = structuredClone(world);
    motion.update(world, gun);
    const count: number = history.length;
    motion.update(world, gun);
    assert.equal(history.length, count);
    if (i === 4) {
      slow.update(world, gun);
      assert.equal(delayed, history.at(-1));
    }
    assert.deepEqual(world, before);
  }
  assert.ok(history[0]! > .5 && history[0]! < 1);
  assert.equal(history[1], 1);
  for (let i = 2; i <= 9; i++) assert.ok(history[i]! < history[i-1]!);
  assert.equal(history[9], 0);
  assert.equal(history.length, 10);
});

test('artillery: neither a cooldown reset nor another gun’s shell is sufficient', () => {
  const { world, gun } = battery();
  const other = spawn(world, 'top', { ...gun.pos, x: gun.pos.x + 20 }, 0, false);
  const motions: number[] = [];
  const watch = artilleryMotion(amount => motions.push(amount));
  const elsewhere = artilleryMotion(amount => motions.push(amount));
  watch.update(world, gun);
  elsewhere.update(world, other);
  step(world, idle);
  elsewhere.update(world, other);
  world.blasts[0]!.side = 'us';
  watch.update(world, gun);
  assert.equal(motions.length, 0);
});

test('artillery: reduced motion, first sight, pooling and re-entry never replay a shot', () => {
  const { world, gun } = battery();
  const actors = cast(), still = cast(undefined, true);
  actors.update(world);
  still.update(world);
  const model = actors.root.getObjectByName('top-' + gun.id);
  const reduced = still.root.getObjectByName('top-' + gun.id);
  assert.ok(model instanceof Mesh && reduced instanceof Mesh);
  const barrel = model.geometry.getAttribute('position');
  const rest = barrel.array.slice();
  step(world, idle);
  actors.update(world);
  still.update(world);
  assert.ok(barrel.version > 0);
  assert.equal(reduced.geometry.getAttribute('position').version, 0);
  assert.deepEqual(reduced.geometry.getAttribute('position').array, rest);
  const version = barrel.version;
  actors.update(world);
  assert.equal(barrel.version, version);
  world.p.pos.x += 2300;
  actors.update(world);
  assert.equal(model.visible, false);
  world.p.pos.x -= 2300;
  actors.update(world);
  assert.equal(model.visible, true);
  assert.deepEqual(barrel.array, rest);
  step(world, idle);
  actors.update(world);
  assert.deepEqual(barrel.array, rest);

  // Reassign a gun during its next kick while the shell is still live.
  gun.cd = 0;
  step(world, idle);
  actors.update(world);
  step(world, idle);
  actors.update(world);
  assert.notDeepEqual(barrel.array, rest);
  gun.hp = 0;
  const fresh = spawn(world, 'top', gun.pos, gun.face, false);
  fresh.cd = gun.cd;
  actors.update(world);
  assert.equal(actors.root.getObjectByName('top-' + fresh.id), model);
  assert.deepEqual(barrel.array, rest);
  release(actors.root);
  release(still.root);
});
